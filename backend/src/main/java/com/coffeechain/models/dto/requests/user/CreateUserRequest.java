package com.coffeechain.models.dto.requests.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Pattern(regexp = "^0\\d{9}$", message = "{validation.phone}") String phone,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Pattern(regexp = "STAFF|MANAGER|OWNER", message = "{validation.user.role}") String role,
        Long branchId) {}
