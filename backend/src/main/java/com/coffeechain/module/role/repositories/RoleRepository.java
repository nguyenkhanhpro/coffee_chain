package com.coffeechain.module.role.repositories;

import com.coffeechain.models.entity.MembershipTier;
import com.coffeechain.models.entity.Role;
import com.coffeechain.models.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(String name);
}

