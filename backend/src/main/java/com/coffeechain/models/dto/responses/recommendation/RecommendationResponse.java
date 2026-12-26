package com.coffeechain.models.dto.responses.recommendation;

public record RecommendationResponse(
        Long productId,
        String name,
        Long categoryId,
        long basePrice,
        long price,
        double score,
        String reason)
{}
