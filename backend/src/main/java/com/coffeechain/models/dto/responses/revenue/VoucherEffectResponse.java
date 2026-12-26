package com.coffeechain.models.dto.responses.revenue;

public record VoucherEffectResponse(Long voucherId, String code, long issued, long used, double useRate,
                                    long completedOrders, long discountGiven, long revenue) {
}
