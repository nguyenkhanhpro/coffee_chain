package com.coffeechain.module.point.controller;

import com.coffeechain.models.dto.requests.point.PointTransactionSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.point.PointTransactionResponse;
import com.coffeechain.models.dto.responses.point.PointsResponse;
import com.coffeechain.module.point.services.PointService;
import com.coffeechain.security.ManagerOrAbove;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/{userId}/points")
@RequiredArgsConstructor
@ManagerOrAbove
public class PointAdminController {

    private final PointService pointService;
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<PointsResponse> get(@PathVariable Long userId) {
        return responses.ok(pointService.getPoints(userId));
    }

    @PostMapping("/transactions/search")
    public ApiResponse<PagedModel<PointTransactionResponse>> search(
            @PathVariable Long userId,
            @RequestBody @Valid PointTransactionSearchRequest request,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(pointService.searchTransactions(userId, request, page, size)));
    }
}