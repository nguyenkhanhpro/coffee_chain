package com.coffeechain.module.membership.repositories;

import com.coffeechain.models.entity.MembershipTier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembershipTierRepository extends JpaRepository<MembershipTier, Long> {

    List<MembershipTier> findAllByOrderBySpendingThresholdAsc();

    Optional<MembershipTier> findFirstByOrderBySpendingThresholdAsc();                       // hạng thấp nhất

    Optional<MembershipTier> findFirstBySpendingThresholdGreaterThanOrderBySpendingThresholdAsc(Long threshold);   // hạng kế tiếp

    Optional<MembershipTier> findFirstBySpendingThresholdLessThanEqualOrderBySpendingThresholdDesc(Long spending); // hạng ứng với mức chi tiêu

    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    boolean existsBySpendingThreshold(Long threshold);
    boolean existsBySpendingThresholdAndIdNot(Long threshold, Long id);
}