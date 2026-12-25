package com.coffeechain.models.dto.requests.order;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrderItemRequest(
        @NotNull Long productId,
        @NotNull @Min(1) @Max(99) Integer quantity,
        List<@NotNull Long> optionIds,
        @Size(max = 255) String note) {}

