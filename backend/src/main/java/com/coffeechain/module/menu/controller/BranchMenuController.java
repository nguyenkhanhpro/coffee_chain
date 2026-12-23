package com.coffeechain.module.menu.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.menu.BranchProductRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.menu.BranchMenuItemResponse;
import com.coffeechain.models.dto.responses.menu.BranchMenuResponse;
import com.coffeechain.module.menu.services.BranchMenuService;
import com.coffeechain.security.StaffOrAbove;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/branches/{branchId}")
@RequiredArgsConstructor
public class BranchMenuController {

    private final BranchMenuService branchMenuService;
    private final ApiResponses responses;

    // B03: khách xem thực đơn của chi nhánh (công khai).
    // includeUnavailable=true chỉ dành cho OWNER hoặc nhân viên/quản lý của chi nhánh đó.
    @GetMapping("/menu")
    public ApiResponse<BranchMenuResponse> menu(
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "false") boolean includeUnavailable,
            @AuthenticationPrincipal AuthPrincipal actor) {
        if (includeUnavailable) {
            assertBranchAccess(actor, branchId);
        }
        return responses.ok(branchMenuService.getMenu(branchId, includeUnavailable));
    }

    // B04: OWNER sửa mọi chi nhánh; MANAGER/STAFF chỉ sửa chi nhánh của mình
    @StaffOrAbove
    @PutMapping("/products/{productId}")
    public ApiResponse<BranchMenuItemResponse> updateItem(
            @PathVariable Long branchId,
            @PathVariable Long productId,
            @Valid @RequestBody BranchProductRequest request,
            @AuthenticationPrincipal AuthPrincipal actor) {
        assertBranchAccess(actor, branchId);
        return responses.ok("menu.item.updated", branchMenuService.updateItem(branchId, productId, request));
    }

    private void assertBranchAccess(AuthPrincipal actor, Long branchId) {
        boolean allowed = actor != null && (actor.isOwner() || branchId.equals(actor.branchId()));
        if (!allowed) {
            throw new AccessDeniedException("Không có quyền với chi nhánh này");
        }
    }
}