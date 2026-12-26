package com.coffeechain.models.dto.responses.order;

import com.coffeechain.models.enums.FulfillmentType;

import java.util.List;

public record ReorderResponse(Long branchId, FulfillmentType fulfillmentType, Long addressId,
                              List<Line> items, List<Skipped> unavailable) {
    public record Line(Long productId, String productName, int quantity, String note,
                       List<Long> optionIds, long unitPrice) {}
    public record Skipped(Long productId, String productName, String reason) {}
}
