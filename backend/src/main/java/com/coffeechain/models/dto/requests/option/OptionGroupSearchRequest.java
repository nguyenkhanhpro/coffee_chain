package com.coffeechain.models.dto.requests.option;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OptionGroupSearchRequest(
        @Size(max = 50) String searchText,
        Boolean required,                     // null = lấy cả hai
        @Pattern(regexp = "id|name", message = "{validation.optionGroup.sortBy}")
        String sortBy,
        @Pattern(regexp = "(?i)asc|desc", message = "{validation.search.direction}")
        String direction
) {}