package com.coffeechain.models.dto.responses.revenue;

public record TopProductResponse(Long productId, String name, long quantity, long revenue) {
}
