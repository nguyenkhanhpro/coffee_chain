package com.coffeechain.module.order.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.module.order.realtime.OrderStreamHub;
import com.coffeechain.security.StaffOrAbove;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequiredArgsConstructor
public class OrderStreamController {
    private final OrderStreamHub hub;

    // B10: OWNER nghe mọi chi nhánh; MANAGER/STAFF chỉ chi nhánh của mình
    @StaffOrAbove
    @GetMapping(value = "/api/branches/{branchId}/orders/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable Long branchId, @AuthenticationPrincipal AuthPrincipal actor) {
        if (!actor.isOwner() && !branchId.equals(actor.branchId()))
            throw new AccessDeniedException("order.branch.forbidden");
        return hub.subscribe(branchId);
    }
}