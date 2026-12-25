package com.coffeechain.models.dto.responses.order;

import com.coffeechain.models.enums.FulfillmentType;
import com.coffeechain.models.enums.OrderStatus;

import java.time.Instant;

public record OrderSummaryResponse(Long id, Long userId, Long branchId, FulfillmentType fulfillmentType,
                                   OrderStatus status, long subtotal, long shippingFee, long voucherDiscount,
                                   long walletUsed,
                                   long payableAmount, Instant createdAt) {
}
