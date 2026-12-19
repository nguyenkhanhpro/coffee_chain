package com.coffeechain.models.dto.requests.user;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserSearchRequest(
        @Size(max = 100) String searchText,
        @Pattern(regexp = "CUSTOMER|STAFF|MANAGER|OWNER", message = "{validation.user.role}") String role,
        Long branchId,
        Boolean active,                                   // null = lấy cả hai
        @Pattern(regexp = "id|fullName|createdAt", message = "{validation.user.sortBy}") String sortBy,
        @Pattern(regexp = "(?i)asc|desc", message = "{validation.search.direction}") String direction) {}
