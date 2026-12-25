package com.coffeechain.models.dto.responses.order;

import com.coffeechain.models.enums.FulfillmentType;
import com.coffeechain.models.enums.OrderStatus;

import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, Long userId, Long branchId, FulfillmentType fulfillmentType, Long addressId,
                            OrderStatus status, long subtotal, long shippingFee, long voucherDiscount, long walletUsed,
                            long payableAmount, Long userVoucherId, Instant createdAt, Instant paidAt,
                            Instant completedAt, Instant cancelledAt, List<OrderLineResponse> lines) {
}
