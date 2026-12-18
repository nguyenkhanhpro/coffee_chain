package com.coffeechain.models.dto.requests.product;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProductRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull Long categoryId,
        @Size(max = 2000) String description,
        @NotNull @Min(0) Long basePrice,
        List<Long> optionGroupIds
) {}
