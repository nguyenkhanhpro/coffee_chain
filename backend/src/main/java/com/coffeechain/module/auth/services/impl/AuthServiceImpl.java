package com.coffeechain.module.auth.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.UnauthorizedException;
import com.coffeechain.middleware.JwtService;
import com.coffeechain.models.dto.requests.auth.ChangePasswordRequest;
import com.coffeechain.models.dto.requests.auth.LoginRequest;
import com.coffeechain.models.dto.requests.auth.ZaloLoginRequest;
import com.coffeechain.models.dto.responses.auth.AuthResponse;
import com.coffeechain.models.dto.responses.user.UserResponse;
import com.coffeechain.models.entity.User;
import com.coffeechain.models.entity.Wallet;
import com.coffeechain.module.auth.client.ZaloClient;
import com.coffeechain.module.auth.client.ZaloProfile;
import com.coffeechain.module.auth.services.AuthService;
import com.coffeechain.module.role.repositories.RoleRepository;
import com.coffeechain.module.user.repositories.MembershipTierRepository;
import com.coffeechain.module.user.repositories.UserRepository;
import com.coffeechain.module.user.repositories.WalletRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final MembershipTierRepository tierRepository;
    private final WalletRepository walletRepository;
    private final ZaloClient zaloClient;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AuthResponse zaloLogin(ZaloLoginRequest request) {
        ZaloProfile profile = zaloClient.me(request.accessToken());
        User user = userRepository.findByZaloId(profile.id()).orElseGet(() -> registerCustomer(profile));
        if (!user.isActive()) {
            throw new UnauthorizedException("auth.account.disabled");
        }
        return issue(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByPhone(request.phone())
                .filter(u -> u.getPasswordHash() != null
                        && passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("auth.invalidCredentials"));
        if (!user.isActive()) {
            throw new UnauthorizedException("auth.account.disabled");
        }
        return issue(user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new UnauthorizedException("auth.account.disabled"));
        if (user.getPasswordHash() == null) {
            throw new BadRequestException("auth.password.notSet");      // tài khoản Zalo không có mật khẩu
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("auth.password.wrong");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    private User registerCustomer(ZaloProfile profile) {
        User user = new User();
        user.setZaloId(profile.id());
        user.setFullName(profile.name());
        user.setRole(roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("Thiếu role CUSTOMER trong DB")));
        user.setTier(tierRepository.findFirstByOrderBySpendingThresholdAsc().orElse(null));   // hạng thấp nhất (Đồng)
        user = userRepository.save(user);

        Wallet wallet = new Wallet();
        wallet.setUserId(user.getId());
        walletRepository.save(wallet);
        return user;
    }

    private AuthResponse issue(User user) {
        return new AuthResponse(jwtService.generate(user), "Bearer",
                jwtService.expiresInSeconds(), UserResponse.from(user));
    }
}