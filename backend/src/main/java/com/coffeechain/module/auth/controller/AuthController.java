package com.coffeechain.module.auth.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.auth.ChangePasswordRequest;
import com.coffeechain.models.dto.requests.auth.LoginRequest;
import com.coffeechain.models.dto.requests.auth.ZaloLoginRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.auth.AuthResponse;
import com.coffeechain.module.auth.services.AuthService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final ApiResponses responses;

    @PostMapping("/zalo-login")
    public ApiResponse<AuthResponse> zaloLogin(@Valid @RequestBody ZaloLoginRequest request) {
        return responses.ok(authService.zaloLogin(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return responses.ok(authService.login(request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal AuthPrincipal actor,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(actor.id(), request);
        return responses.message("auth.password.changed");
    }
}