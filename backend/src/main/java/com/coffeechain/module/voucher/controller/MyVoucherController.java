package com.coffeechain.module.voucher.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.voucher.DiscountPreviewRequest;
import com.coffeechain.models.dto.requests.voucher.MyVoucherSearchRequest;
import com.coffeechain.models.dto.requests.voucher.RedeemVoucherRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.voucher.DiscountPreviewResponse;
import com.coffeechain.models.dto.responses.voucher.RedeemableVoucherResponse;
import com.coffeechain.models.dto.responses.voucher.UserVoucherResponse;
import com.coffeechain.module.voucher.services.VoucherService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/vouchers")
@RequiredArgsConstructor
public class MyVoucherController {
    private final VoucherService service;
    private final ApiResponses responses;

    @GetMapping("/redeemable")
    public ApiResponse<List<RedeemableVoucherResponse>> redeemable(@AuthenticationPrincipal AuthPrincipal actor) {
        return responses.ok(service.redeemable(actor.id()));
    }

    @PostMapping("/redeem")
    public ApiResponse<UserVoucherResponse> redeem(@AuthenticationPrincipal AuthPrincipal actor,
                                                   @Valid @RequestBody RedeemVoucherRequest r) {
        return responses.ok("voucher.redeemed", service.redeem(actor.id(), r.voucherId()));
    }

    @PostMapping("/search")
    public ApiResponse<PagedModel<UserVoucherResponse>> search(@AuthenticationPrincipal AuthPrincipal actor,
                                                               @Valid @RequestBody MyVoucherSearchRequest r,
                                                               @RequestParam(defaultValue = "0") @Min(0) int page,
                                                               @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(service.mySearch(actor.id(), r, page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserVoucherResponse> detail(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok(service.myDetail(actor.id(), id));
    }

    @PostMapping("/{id}/preview")
    public ApiResponse<DiscountPreviewResponse> preview(@AuthenticationPrincipal AuthPrincipal actor,
                                                        @PathVariable Long id, @Valid @RequestBody DiscountPreviewRequest r) {
        return responses.ok(service.preview(actor.id(), id, r.orderAmount()));
    }
}
