package com.coffeechain.models.dto.responses.voucher;

import com.coffeechain.models.enums.DiscountType;
import com.coffeechain.models.enums.VoucherState;

import java.time.Instant;

public record VoucherResponse(Long id, String code, DiscountType discountType, Long discountValue,
                              Long minOrderValue, Long maxDiscount, Long minTierId, Integer redeemPoints,
                              Integer maxUses, Integer usedCount, Integer remaining,
                              Instant startAt, Instant endAt, Boolean active, VoucherState state) {}

