package com.coffeechain.module.user.repositories;

import com.coffeechain.models.entity.MembershipTier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MembershipTierRepository extends JpaRepository<MembershipTier, Long> {
    Optional<MembershipTier> findFirstByOrderBySpendingThresholdAsc();
}