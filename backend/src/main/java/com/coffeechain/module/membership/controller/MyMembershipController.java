package com.coffeechain.module.membership.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.membership.MyMembershipResponse;
import com.coffeechain.module.membership.services.MembershipTierService;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/membership")
@RequiredArgsConstructor
public class MyMembershipController {

    private final MembershipTierService tierService;
    private final ApiResponses responses;

    // Mọi người đã đăng nhập (SecurityConfig: anyRequest().authenticated())
    @GetMapping
    public ApiResponse<MyMembershipResponse> myMembership(@AuthenticationPrincipal AuthPrincipal actor) {
        return responses.ok(tierService.myMembership(actor.id()));
    }
}