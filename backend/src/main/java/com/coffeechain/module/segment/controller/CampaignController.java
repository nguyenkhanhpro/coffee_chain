package com.coffeechain.module.segment.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.segment.CampaignRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.segment.CampaignCreatedResponse;
import com.coffeechain.models.dto.responses.segment.CampaignResponse;
import com.coffeechain.module.segment.services.CampaignService;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/campaigns")
@RequiredArgsConstructor
public class CampaignController {
    private final CampaignService service;
    private final ApiResponses responses;

    @OwnerOnly
    @PostMapping
    public ApiResponse<CampaignCreatedResponse> create(@AuthenticationPrincipal AuthPrincipal me,
                                                       @Valid @RequestBody CampaignRequest r) {
        return responses.ok(service.create(me.id(), r));
    }

    @OwnerOnly
    @GetMapping
    public ApiResponse<List<CampaignResponse>> list() {
        return responses.ok(service.list());
    }
}
