package com.plant_fetlilizer_ai.product_service.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.plant_fetlilizer_ai.product_service.exception.CustomException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.List;

@Component
public class AuthClient {
    private static final int MAX_IDS_PER_REQUEST = 100;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AuthClient(RestClient.Builder builder,
                      ObjectMapper objectMapper,
                      @Value("${auth.service.base-url:http://localhost:8081}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
    }

    public List<UserName> getUserNames(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }

        List<UserName> userNames = new ArrayList<>();
        for (int start = 0; start < userIds.size(); start += MAX_IDS_PER_REQUEST) {
            List<Long> batch = userIds.subList(start, Math.min(start + MAX_IDS_PER_REQUEST, userIds.size()));
            userNames.addAll(fetchUserNames(batch));
        }
        return userNames;
    }

    public AuthenticatedUser getAuthenticatedUser(String authorization) {
        JsonNode response;
        try {
            response = restClient.get()
                    .uri("/api/v1/auth/session")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value()) {
                throw new CustomException(getUnauthorizedMessage(ex), HttpStatus.UNAUTHORIZED);
            }
            throw new CustomException(
                    "Auth service rejected identity validation with HTTP " + ex.getStatusCode().value(),
                    HttpStatus.BAD_GATEWAY);
        } catch (RestClientException ex) {
            throw new CustomException("Auth service is unavailable", HttpStatus.BAD_GATEWAY);
        }

        JsonNode data = response == null ? null : response.get("data");
        JsonNode userId = data == null ? null : data.get("userId");
        JsonNode roles = data == null ? null : data.get("roles");
        if (response == null || !response.path("success").asBoolean()
                || userId == null || !userId.canConvertToLong() || userId.longValue() <= 0
                || roles == null || !roles.isArray()) {
            throw new CustomException("Auth service returned an invalid session response",
                    HttpStatus.BAD_GATEWAY);
        }

        List<String> roleNames = new ArrayList<>();
        roles.forEach(role -> {
            if (role.isTextual()) {
                roleNames.add(role.textValue());
            }
        });
        return new AuthenticatedUser(userId.longValue(), roleNames);
    }

    private String getUnauthorizedMessage(RestClientResponseException ex) {
        try {
            JsonNode errorResponse = objectMapper.readTree(ex.getResponseBodyAsString());
            JsonNode message = errorResponse.get("message");
            if (message != null && message.isTextual() && !message.asText().isBlank()) {
                return message.asText();
            }
        } catch (JsonProcessingException ignored) {
            return "Auth service rejected the session with HTTP 401 and an unreadable response.";
        }
        return "Auth service rejected the session with HTTP 401 and no error message.";
    }

    private List<UserName> fetchUserNames(List<Long> userIds) {
        JsonNode response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/auth/users/names")
                            .queryParam("ids", userIds.stream().map(String::valueOf).toArray())
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new CustomException("Could not retrieve product creator names from auth service",
                    HttpStatus.BAD_GATEWAY);
        }

        JsonNode data = response == null ? null : response.get("data");
        if (response == null || !response.path("success").asBoolean() || data == null || !data.isArray()) {
            throw new CustomException("Auth service returned an invalid creator response",
                    HttpStatus.BAD_GATEWAY);
        }

        List<UserName> userNames = new ArrayList<>();
        for (JsonNode user : data) {
            JsonNode userId = user.get("userId");
            JsonNode name = user.get("name");
            if (userId != null && userId.canConvertToLong() && name != null && name.isTextual()) {
                userNames.add(new UserName(userId.longValue(), name.textValue()));
            }
        }
        return userNames;
    }

    public record UserName(Long userId, String name) {}

    public record AuthenticatedUser(Long userId, List<String> roles) {}
}
