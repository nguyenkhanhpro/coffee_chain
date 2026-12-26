package com.coffeechain.module.revenue.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.revenue.RevenueResponse;
import com.coffeechain.models.dto.responses.revenue.TopProductResponse;
import com.coffeechain.models.dto.responses.revenue.VoucherEffectResponse;
import com.coffeechain.module.revenue.services.StatsService;
import com.coffeechain.security.ManagerOrAbove;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/stats") @RequiredArgsConstructor
public class StatsController {
    private final StatsService stats;
    private final ApiResponses responses;

    @ManagerOrAbove
    @GetMapping("/revenue")
    public ApiResponse<RevenueResponse> revenue(@AuthenticationPrincipal AuthPrincipal me,
                                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                @RequestParam(required = false) Long branchId,
                                                @RequestParam(defaultValue = "DAY") String groupBy) {
        return responses.ok(stats.revenue(scope(me), branchId, from, to, groupBy));
    }

    @ManagerOrAbove @GetMapping("/top-products")
    public ApiResponse<List<TopProductResponse>> topProducts(@AuthenticationPrincipal AuthPrincipal me,
                                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                             @RequestParam(required = false) Long branchId,
                                                             @RequestParam(defaultValue = "10") int limit,
                                                             @RequestParam(defaultValue = "QUANTITY") String sortBy) {
        return responses.ok(stats.topProducts(scope(me), branchId, from, to, limit, sortBy));
    }

    @OwnerOnly
    @GetMapping("/voucher-effectiveness")
    public ApiResponse<List<VoucherEffectResponse>> voucher(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return responses.ok(stats.voucherEffectiveness(from, to));
    }

    /** null = chủ chuỗi; còn lại buộc phải có chi nhánh, tránh quản lý lỗi dữ liệu vô tình xem toàn chuỗi. */
    private Long scope(AuthPrincipal me) {
        if (me.isOwner()) return null;
        if (me.branchId() == null) throw new AccessDeniedException("order.branch.forbidden");
        return me.branchId();
    }
}
