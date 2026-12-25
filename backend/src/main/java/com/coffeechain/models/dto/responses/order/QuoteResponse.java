package com.coffeechain.models.dto.responses.order;

import com.coffeechain.models.enums.OrderStatus;

import java.util.List;

public record QuoteResponse(List<OrderLineResponse> lines, long subtotal, long shippingFee,
                            long voucherDiscount, long walletUsed, long payableAmount, OrderStatus nextStatus) {
}
