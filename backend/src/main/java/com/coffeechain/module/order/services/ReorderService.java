package com.coffeechain.module.order.services;

import com.coffeechain.models.dto.responses.order.ReorderResponse;

public interface ReorderService {
    ReorderResponse reorder(Long userId, Long orderId);
}
