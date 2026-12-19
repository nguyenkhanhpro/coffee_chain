package com.coffeechain.models.dto.requests.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank @Pattern(regexp = "^0\\d{9}$", message = "{validation.phone}") String phone,
        @NotBlank @Size(max = 150) String fullName,
        @Pattern(regexp = "STAFF|MANAGER|OWNER", message = "{validation.user.role}") String role,
        Long branchId,
        @Size(min = 8, max = 72) String password) {}
