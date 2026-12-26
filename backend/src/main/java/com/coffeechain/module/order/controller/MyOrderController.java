package com.coffeechain.module.order.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.order.CreateOrderRequest;
import com.coffeechain.models.dto.requests.order.MyOrderSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.order.OrderResponse;
import com.coffeechain.models.dto.responses.order.OrderSummaryResponse;
import com.coffeechain.models.dto.responses.order.PaymentInfoResponse;
import com.coffeechain.models.dto.responses.order.QuoteResponse;
import com.coffeechain.module.order.services.OrderLifecycleService;
import com.coffeechain.module.order.services.OrderService;
import com.coffeechain.module.zaloOrder.services.ZaloPaymentService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/orders")
@RequiredArgsConstructor
public class MyOrderController {
    private final OrderService service;
    private final ApiResponses responses;
    private final OrderLifecycleService lifecycle;
    private final ZaloPaymentService zaloPayment;

    @PostMapping("/quote")
    public ApiResponse<QuoteResponse> quote(@AuthenticationPrincipal AuthPrincipal actor,
                                            @Valid @RequestBody CreateOrderRequest r) {
        return responses.ok(service.quote(actor.id(), r));
    }

    @PostMapping
    public ApiResponse<OrderResponse> create(@AuthenticationPrincipal AuthPrincipal actor,
                                             @Valid @RequestBody CreateOrderRequest r) {
        return responses.ok("order.created", service.create(actor.id(), r));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> detail(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok(service.myDetail(actor.id(), id));
    }

    @PostMapping("/search")
    public ApiResponse<PagedModel<OrderSummaryResponse>> search(@AuthenticationPrincipal AuthPrincipal actor,
                                                                @Valid @RequestBody MyOrderSearchRequest r,
                                                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                                                @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(service.mySearch(actor.id(), r, page, size)));
    }

    @PostMapping("/{id}/payment-info")
    public ApiResponse<PaymentInfoResponse> paymentInfo(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok(zaloPayment.paymentInfo(actor.id(), id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderResponse> cancel(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok("order.cancelled", lifecycle.cancelMine(actor.id(), id));
    }
}
