package com.coffeechain.module.order.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.order.ReorderResponse;
import com.coffeechain.module.order.services.ReorderService;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/orders")
@RequiredArgsConstructor
public class ReorderController {
    private final ReorderService service;
    private final ApiResponses responses;

    @PostMapping("/{id}/reorder")
    public ApiResponse<ReorderResponse> reorder(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return responses.ok(service.reorder(me.id(), id));
    }
}
