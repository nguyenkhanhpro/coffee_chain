package com.coffeechain.module.address.repositories;

import com.coffeechain.models.entity.DeliveryAddress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryAddressRepository extends JpaRepository<DeliveryAddress, Long> {

    List<DeliveryAddress> findByUserIdAndActiveTrueOrderByDefaultAddressDescIdAsc(Long userId);

    List<DeliveryAddress> findByUserIdAndActiveTrueAndDefaultAddressTrue(Long userId);

    Optional<DeliveryAddress> findByIdAndUserIdAndActiveTrue(Long id, Long userId);

    long countByUserIdAndActiveTrue(Long userId);

    boolean existsByUserIdAndActiveTrueAndAddressLineIgnoreCase(Long userId, String addressLine);

    boolean existsByUserIdAndActiveTrueAndAddressLineIgnoreCaseAndIdNot(Long userId, String addressLine, Long id);

    Optional<DeliveryAddress> findFirstByUserIdAndActiveFalseAndAddressLineIgnoreCaseOrderByIdAsc(Long userId, String addressLine);

    Optional<DeliveryAddress> findFirstByUserIdAndActiveTrueOrderByIdAsc(Long userId);
}