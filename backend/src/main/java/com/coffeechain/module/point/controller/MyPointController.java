package com.coffeechain.module.point.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.point.PointTransactionSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.point.PointTransactionResponse;
import com.coffeechain.models.dto.responses.point.PointsResponse;
import com.coffeechain.module.point.services.PointService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/points")
@RequiredArgsConstructor
public class MyPointController {

    private final PointService pointService;
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<PointsResponse> get(@AuthenticationPrincipal AuthPrincipal actor) {
        return responses.ok(pointService.getPoints(actor.id()));
    }

    @PostMapping("/transactions/search")
    public ApiResponse<PagedModel<PointTransactionResponse>> search(
            @AuthenticationPrincipal AuthPrincipal actor,
            @RequestBody @Valid PointTransactionSearchRequest request,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(pointService.searchTransactions(actor.id(), request, page, size)));
    }
}