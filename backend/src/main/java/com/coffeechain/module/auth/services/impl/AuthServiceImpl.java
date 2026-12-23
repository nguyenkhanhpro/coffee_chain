package com.coffeechain.module.auth.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.UnauthorizedException;
import com.coffeechain.middleware.JwtService;
import com.coffeechain.models.dto.requests.auth.ChangePasswordRequest;
import com.coffeechain.models.dto.requests.auth.LoginRequest;
import com.coffeechain.models.dto.requests.auth.ZaloLoginRequest;
import com.coffeechain.models.dto.responses.auth.AuthResponse;
import com.coffeechain.models.dto.responses.user.UserResponse;
import com.coffeechain.models.entity.User;
import com.coffeechain.models.entity.wallet.Wallet;
import com.coffeechain.module.auth.client.ZaloClient;
import com.coffeechain.module.auth.client.ZaloProfile;
import com.coffeechain.module.auth.services.AuthService;
import com.coffeechain.module.role.repositories.RoleRepository;
import com.coffeechain.module.membership.repositories.MembershipTierRepository;
import com.coffeechain.module.user.repositories.UserRepository;
import com.coffeechain.module.wallet.repositories.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        ZaloProfile profile = zaloClient.me(request.accessToken(), request.phoneCode());

        User user = userRepository.findByZaloId(profile.id()).orElse(null);

        if (user == null) {
            // Số điện thoại do Zalo xác thực, khớp với tài khoản đã tạo sẵn thì gắn zaloId
            user = userRepository.findByPhone(profile.phone()).orElse(null);
            if (user != null) {
                boolean customer = "CUSTOMER".equals(user.getRole().getName());
                // Tài khoản nội bộ chỉ được gắn khi chưa gắn Zalo nào,
                // tránh bị chiếm lại nếu số điện thoại đổi chủ
                if (!customer && user.getZaloId() != null) {
                    throw new ConflictException("auth.zalo.phone-linked");
                }
                user.setZaloId(profile.id());
            }
        }

        if (user == null) {
            user = registerCustomer(profile);
        } else if (user.getPhone() == null) {
            user.setPhone(profile.phone());
        }

        if (!user.isActive()) {
            throw new UnauthorizedException("auth.account.disabled");
        }
        return issue(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByPhone(request.phone())
                .orElseThrow(() -> new UnauthorizedException("auth.login.invalid"));
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("auth.login.invalid");
        }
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
        user.setPhone(profile.phone());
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