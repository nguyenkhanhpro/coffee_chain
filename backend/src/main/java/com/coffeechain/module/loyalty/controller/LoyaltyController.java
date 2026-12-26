package com.coffeechain.module.loyalty.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.loyalty.LoyaltyResponse;
import com.coffeechain.module.loyalty.repositories.LoyaltyRepository;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/loyalty") @RequiredArgsConstructor
public class LoyaltyController {
    private final LoyaltyRepository repo;
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<LoyaltyResponse> get(@AuthenticationPrincipal AuthPrincipal me,
                                            @RequestParam(defaultValue = "10") int limit) {
        int l = Math.max(1, Math.min(limit, 50));
        return responses.ok(new LoyaltyResponse(repo.tier(me.id()).orElse(null), repo.points(me.id()),
                repo.walletBalance(me.id()), repo.pointHistory(me.id(), l), repo.walletHistory(me.id(), l)));
    }
}
