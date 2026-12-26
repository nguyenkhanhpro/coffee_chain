package com.coffeechain.models.dto.responses.recommendation;

import java.util.List;

public record RecommendationsResponse(
        String strategy,
        List<RecommendationResponse> items) {
}
