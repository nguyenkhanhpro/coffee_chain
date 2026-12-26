package com.coffeechain.module.recommendation.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.recommendation.RecommendationsResponse;
import com.coffeechain.module.recommendation.services.RecommendationService;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@RequiredArgsConstructor
public class RecommendationController {
    private final RecommendationService service;
    private final ApiResponses responses;

    @GetMapping("/for-you")
    public ApiResponse<RecommendationsResponse> forYou(@AuthenticationPrincipal AuthPrincipal me,
                                                       @RequestParam Long branchId,
                                                       @RequestParam(defaultValue = "10") int limit) {
        return responses.ok(service.forYou(me.id(), branchId, limit));
    }

    @GetMapping("/together")
    public ApiResponse<RecommendationsResponse> together(@RequestParam List<Long> productIds,
                                                         @RequestParam Long branchId,
                                                         @RequestParam(defaultValue = "5") int limit) {
        return responses.ok(service.together(branchId, productIds, limit));
    }
}
