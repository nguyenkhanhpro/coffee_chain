package com.coffeechain.middleware;

import com.coffeechain.models.entity.Role;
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
import org.springframework.transaction.annotation.Transactional;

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
    @Transactional
    public void run(ApplicationArguments args) {
        if (phone.isBlank() || userRepository.existsByRoleName("OWNER")) return;
        Role ownerRole = roleRepository.findByName("OWNER")
                .orElseThrow(() -> new IllegalStateException("Thiếu role OWNER trong DB"));
        User u = new User();
        u.setPhone(phone);
        u.setFullName(name);
        u.setRole(ownerRole);
        if (!password.isBlank()) u.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(u);
    }
}
