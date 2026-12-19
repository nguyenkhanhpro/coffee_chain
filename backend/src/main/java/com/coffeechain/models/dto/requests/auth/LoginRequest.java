package com.coffeechain.models.dto.requests.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String phone, @NotBlank String password) {}
