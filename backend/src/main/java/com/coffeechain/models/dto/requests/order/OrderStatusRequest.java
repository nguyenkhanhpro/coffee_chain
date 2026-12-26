package com.coffeechain.models.dto.requests.order;

import com.coffeechain.models.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(
        @NotNull OrderStatus status
) {}
