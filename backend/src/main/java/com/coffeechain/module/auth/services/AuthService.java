package com.coffeechain.module.auth.services;

import com.coffeechain.models.dto.requests.auth.ChangePasswordRequest;
import com.coffeechain.models.dto.requests.auth.LoginRequest;
import com.coffeechain.models.dto.requests.auth.ZaloLoginRequest;
import com.coffeechain.models.dto.responses.auth.AuthResponse;

public interface AuthService {
    AuthResponse zaloLogin(ZaloLoginRequest request);
    AuthResponse login(LoginRequest request);
    void changePassword(Long userId, ChangePasswordRequest request);
}
