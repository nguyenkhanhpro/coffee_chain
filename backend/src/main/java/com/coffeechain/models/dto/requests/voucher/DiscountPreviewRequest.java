package com.coffeechain.models.dto.requests.voucher;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record DiscountPreviewRequest(@NotNull @Min(1) Long orderAmount) {
}
