package com.coffeechain.middleware;

import com.coffeechain.models.entity.User;
import com.coffeechain.module.role.repositories.RoleRepository;
import com.coffeechain.module.user.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OwnerBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.owner-phone:}")    private String phone;
    @Value("${app.bootstrap.owner-password:}") private String password;
    @Value("${app.bootstrap.owner-name:Chủ chuỗi}") private String name;

    @Override
    public void run(ApplicationArguments args) {
        if (phone.isBlank() || password.isBlank() || userRepository.existsByRoleName("OWNER")) {
            return;
        }
        User owner = new User();
        owner.setPhone(phone.trim());
        owner.setFullName(name);
        owner.setPasswordHash(passwordEncoder.encode(password));
        owner.setRole(roleRepository.findByName("OWNER").orElseThrow());
        userRepository.save(owner);
        log.info("Đã tạo tài khoản OWNER {}", phone);
    }
}
