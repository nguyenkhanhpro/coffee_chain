package com.coffeechain.models.dto.requests.voucher;

import com.coffeechain.models.enums.DiscountType;
import jakarta.validation.constraints.*;

import java.time.Instant;

public record VoucherRequest(
        @NotBlank @Size(max = 50) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotNull DiscountType discountType,
        @NotNull @Min(1) Long discountValue,
        @Min(0) Long minOrderValue,
        @Min(1) Long maxDiscount,
        Long minTierId,
        @Min(1) Integer redeemPoints,
        @NotNull @Min(1) Integer maxUses,
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        Boolean active) {}

