package com.coffeechain.module.order.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.order.CreateOrderRequest;
import com.coffeechain.models.dto.requests.order.OrderStatusRequest;
import com.coffeechain.models.dto.requests.order.StaffOrderSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.order.OrderResponse;
import com.coffeechain.models.dto.responses.order.OrderSummaryResponse;
import com.coffeechain.module.order.services.OrderLifecycleService;
import com.coffeechain.module.order.services.OrderService;
import com.coffeechain.security.StaffOrAbove;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@StaffOrAbove
@RequiredArgsConstructor
public class OrderController {
    private final OrderService service;
    private final ApiResponses responses;
    private final OrderLifecycleService lifecycle;
    @PostMapping
    public ApiResponse<OrderResponse> create(@AuthenticationPrincipal AuthPrincipal actor,
                                             @Valid @RequestBody CreateOrderRequest r) {
        return responses.ok("order.created", service.createByStaff(actor.id(), scope(actor), r));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> detail(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok(service.detail(id, scope(actor)));
    }

    @PostMapping("/search")
    public ApiResponse<PagedModel<OrderSummaryResponse>> search(@AuthenticationPrincipal AuthPrincipal actor,
                                                                @Valid @RequestBody StaffOrderSearchRequest r,
                                                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                                                @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(service.search(r, scope(actor), page, size)));
    }

    /** OWNER xem mọi chi nhánh (null). Người khác chỉ chi nhánh của mình; thiếu chi nhánh thì từ chối. */
    private Long scope(AuthPrincipal actor) {
        if (actor.isOwner()) return null;
        if (actor.branchId() == null) throw new AccessDeniedException("order.branch.forbidden");
        return actor.branchId();
    }

    @PostMapping("/{id}/status")
    public ApiResponse<OrderResponse> changeStatus(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id,
                                                   @Valid @RequestBody OrderStatusRequest r) {
        return responses.ok("order.status.changed", lifecycle.changeStatus(id, r.status(), actor.id(), scope(actor)));
    }
}
