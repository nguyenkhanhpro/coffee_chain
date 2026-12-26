package com.coffeechain.module.order.services;

import com.coffeechain.models.dto.responses.order.OrderResponse;
import com.coffeechain.models.enums.OrderStatus;
import com.coffeechain.models.enums.PaymentOutcome;

import java.time.Duration;

public interface OrderLifecycleService {
    OrderResponse changeStatus(Long orderId, OrderStatus target, Long actorId, Long branchScope);
    OrderResponse cancelMine(Long userId, Long orderId);
    PaymentOutcome settlePayment(Long orderId, String transId, long amount, boolean success);
    PaymentOutcome simulatePayment(Long orderId, String transId, boolean success);   // chỉ cho dev
    int expirePending(Duration olderThan);
}
