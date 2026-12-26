package com.coffeechain.module.order.realtime;

import java.time.Instant;

public record OrderEvent(Long orderId, Long branchId, String fromStatus, String toStatus, Instant at) {
}