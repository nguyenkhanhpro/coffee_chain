package com.coffeechain.models.dto.requests.category;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategorySearchRequest(
        @Size(max = 100) String searchText,
        @Pattern(regexp = "id|name|createdAt", message = "{validation.category.sortBy}")
        String sortBy,
        @Pattern(regexp = "(?i)asc|desc", message = "{validation.search.direction}")
        String direction
) {}