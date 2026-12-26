package com.coffeechain.module.recommendation.services;

import com.coffeechain.models.dto.responses.recommendation.RecommendationsResponse;

import java.util.Collection;

public interface RecommendationService {
    RecommendationsResponse forYou(Long userId, Long branchId, int limit);
    RecommendationsResponse together(Long branchId, Collection<Long> productIds, int limit);
}

