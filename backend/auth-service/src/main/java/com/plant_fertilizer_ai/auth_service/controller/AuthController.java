package com.plant_fertilizer_ai.auth_service.controller;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import com.plant_fertilizer_ai.auth_service.constants.Messages;
import com.plant_fertilizer_ai.auth_service.dto.LoginRequest;
import com.plant_fertilizer_ai.auth_service.dto.LoginResponse;
import com.plant_fertilizer_ai.auth_service.dto.RegisterRequest;
import com.plant_fertilizer_ai.auth_service.dto.OAuthExchangeRequest;
import com.plant_fertilizer_ai.auth_service.dto.AuthenticatedUserResponse;
import com.plant_fertilizer_ai.auth_service.dto.UserNameResponse;
import com.plant_fertilizer_ai.auth_service.exception.ApiResponse;
import com.plant_fertilizer_ai.auth_service.exception.CustomException;
import com.plant_fertilizer_ai.auth_service.security.JwtUtil;
import com.plant_fertilizer_ai.auth_service.service.AuthService;
import com.plant_fertilizer_ai.auth_service.service.UserService;
import com.plant_fertilizer_ai.auth_service.service.OAuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.List;
import java.util.Set;
import java.util.Collection;

@CrossOrigin(origins = "*", allowedHeaders = "*")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    @Value("${instagram.channel.url}")
    private String instagramChannel;
    private final UserService userService;
    private final AuthService authService;
    private final OAuthService oAuthService;
    private final JwtUtil jwtUtil;

    public AuthController(UserService userService, AuthService authService, OAuthService oAuthService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.authService = authService;
        this.oAuthService = oAuthService;
        this.jwtUtil = jwtUtil;
    }

    Logger logger = LoggerFactory.getLogger(AuthController.class);

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<?>> registerUser(@Valid @RequestBody RegisterRequest request) {
        logger.info("Registering user: {}", request);
        Optional<?> registerResponse = userService.registerUser(request);
        if (registerResponse.isPresent()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    ApiResponse.success(Messages.USER_REGISTER_SUCCESS, registerResponse.get(), 201, null)
            );
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                    ApiResponse.error(Messages.EMAIL_ALREADY_EXISTS, 400)
            );
        }
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> loginUser(@Valid @RequestBody LoginRequest loginRequest) {
        logger.info("Logging in user with email: {}", loginRequest.getEmail());
        LoginResponse loginResponse = authService.authenticate(loginRequest);
        return ResponseEntity.ok(ApiResponse.success(Messages.LOGIN_SUCCESS, loginResponse, 200, loginRequest.getEmail()));
    }

    @PostMapping("/oauth/exchange")
    public ResponseEntity<ApiResponse<LoginResponse>> exchangeOAuthIdentity(
            @Valid @RequestBody OAuthExchangeRequest request) {
        LoginResponse response = oAuthService.exchange(request.idToken());
        return ResponseEntity.ok(ApiResponse.success("Google sign-in successful", response, 200, response.getEmail()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserNameResponse>>> getUsers() {
        return ResponseEntity.ok(ApiResponse.success(
                "Users retrieved successfully", userService.findAllNames(), 200, null));
    }

    @GetMapping("/users/names")
    public ResponseEntity<ApiResponse<List<UserNameResponse>>> getUserNames(
            @RequestParam List<Long> ids) {
        if (ids.isEmpty() || ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new CustomException("Provide between 1 and 100 positive user IDs", HttpStatus.BAD_REQUEST);
        }
        List<UserNameResponse> userNames = userService.findNamesByIds(ids);
        return ResponseEntity.ok(ApiResponse.success("User names retrieved successfully", userNames, 200, null));
    }

    @GetMapping("/session")
    public ResponseEntity<ApiResponse<AuthenticatedUserResponse>> getAuthenticatedUser(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new CustomException("Sign in to continue", HttpStatus.UNAUTHORIZED);
        }

        try {
            String token = authorization.substring(7);
            Object userIdClaim = jwtUtil.extractClaim(token, claims -> claims.get("userId"));
            Object rolesClaim = jwtUtil.extractClaim(token, claims -> claims.get("roles"));
            if (!(userIdClaim instanceof Number userId) || userId.longValue() <= 0) {
                throw new CustomException("Invalid or expired session", HttpStatus.UNAUTHORIZED);
            }

            Set<String> roles = rolesClaim instanceof Collection<?> claimRoles
                    ? claimRoles.stream().filter(String.class::isInstance).map(String.class::cast)
                            .collect(java.util.stream.Collectors.toSet())
                    : Set.of();
            return ResponseEntity.ok(ApiResponse.success(
                    "Session validated",
                    new AuthenticatedUserResponse(userId.longValue(), roles),
                    200,
                    null));
        } catch (ExpiredJwtException ex) {
            throw new CustomException("Session expired. Please sign in again.", HttpStatus.UNAUTHORIZED);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new CustomException("Invalid session token. Please sign in again.", HttpStatus.UNAUTHORIZED);
        }
    }



    @GetMapping("/health")
    public ResponseEntity<ApiResponse<String>> healthCheck() {
        logger.info("Health check endpoint called .....");
        String healthMessage = "Auth Service is running | Instagram Channel: " + instagramChannel;
        return ResponseEntity.ok(ApiResponse.success(Messages.SERVICE_HEALTHY, healthMessage, 200, null));
    }
}
