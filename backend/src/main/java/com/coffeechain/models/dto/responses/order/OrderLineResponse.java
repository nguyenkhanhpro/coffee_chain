package com.coffeechain.models.dto.responses.order;

import java.util.List;

public record OrderLineResponse(
        Long productId,
        String productName,
        int quantity,
        long unitPrice,
        String note,
        List<OrderOptionResponse> options,
        long lineTotal) {
}
