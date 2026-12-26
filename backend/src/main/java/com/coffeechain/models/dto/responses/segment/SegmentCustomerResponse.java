package com.coffeechain.models.dto.responses.segment;

public record SegmentCustomerResponse(Long userId, String fullName, String phoneMasked,
                                      int recency, int frequency, long monetary) {
}
