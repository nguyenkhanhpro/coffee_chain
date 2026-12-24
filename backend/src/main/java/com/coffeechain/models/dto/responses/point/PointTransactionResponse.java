package com.coffeechain.models.dto.responses.point;

import com.coffeechain.models.entity.PointTransaction;
import com.coffeechain.models.enums.PointTransactionType;

import java.time.Instant;

public record PointTransactionResponse(Long id, PointTransactionType type, Integer points,
                                       Long orderId, Instant createdAt) {
    public static PointTransactionResponse from(PointTransaction t) {
        return new PointTransactionResponse(t.getId(), t.getType(), t.getPoints(), t.getOrderId(), t.getCreatedAt());
    }
}