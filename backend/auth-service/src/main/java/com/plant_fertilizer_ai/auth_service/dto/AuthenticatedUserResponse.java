package com.plant_fertilizer_ai.auth_service.dto;

import java.util.Set;

public record AuthenticatedUserResponse(Long userId, Set<String> roles) {}
