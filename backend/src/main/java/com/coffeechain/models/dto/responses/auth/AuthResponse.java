package com.coffeechain.models.dto.responses.auth;

import com.coffeechain.models.dto.responses.user.UserResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
