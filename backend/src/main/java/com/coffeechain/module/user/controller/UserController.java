package com.coffeechain.module.user.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.user.CreateUserRequest;
import com.coffeechain.models.dto.requests.user.UpdateProfileRequest;
import com.coffeechain.models.dto.requests.user.UpdateUserRequest;
import com.coffeechain.models.dto.requests.user.UserSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.user.UserResponse;
import com.coffeechain.module.user.services.UserService;
import com.coffeechain.security.ManagerOrAbove;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@ManagerOrAbove                                       // mặc định cho cả class, 2 endpoint /me ghi đè bên dưới
public class UserController {

    private final UserService userService;
    private final ApiResponses responses;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal AuthPrincipal actor) {
        return responses.ok(userService.me(actor.id()));
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<UserResponse> updateMe(@AuthenticationPrincipal AuthPrincipal actor,
                                              @Valid @RequestBody UpdateProfileRequest request) {
        return responses.ok("user.updated", userService.updateMe(actor.id(), request));
    }

    @PostMapping("/search")
    public ApiResponse<PagedModel<UserResponse>> search(
            @AuthenticationPrincipal AuthPrincipal actor,
            @RequestBody @Valid UserSearchRequest request,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(userService.search(actor, request, page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> get(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok(userService.get(actor, id));
    }

    @PostMapping
    public ApiResponse<UserResponse> create(@AuthenticationPrincipal AuthPrincipal actor,
                                            @Valid @RequestBody CreateUserRequest request) {
        return responses.ok("user.created", userService.create(actor, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<UserResponse> update(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id,
                                            @Valid @RequestBody UpdateUserRequest request) {
        return responses.ok("user.updated", userService.update(actor, id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        userService.delete(actor, id);
        return responses.message("user.deleted");
    }

    @PostMapping("/{id}/restore")
    public ApiResponse<UserResponse> restore(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok("user.restored", userService.restore(actor, id));
    }
}