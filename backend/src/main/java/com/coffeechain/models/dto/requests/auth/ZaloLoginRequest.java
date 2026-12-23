package com.coffeechain.models.dto.requests.auth;

import jakarta.validation.constraints.NotBlank;

public record ZaloLoginRequest(
        @NotBlank String accessToken,
        @NotBlank String phoneCode
) {}
