package com.coffeechain.models.dto.requests.product;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductSearchRequest(
        @Size(max = 100) String searchText,
        Long categoryId,
        @Min(0) Long minPrice,
        @Min(0) Long maxPrice,
        @Pattern(regexp = "id|name|basePrice|createdAt", message = "{validation.product.sortBy}")
        String sortBy,
        @Pattern(regexp = "(?i)asc|desc", message = "{validation.search.direction}")
        String direction
) {}
