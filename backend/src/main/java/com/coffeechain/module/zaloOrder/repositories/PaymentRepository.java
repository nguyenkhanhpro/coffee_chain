package com.coffeechain.module.zaloOrder.repositories;

import com.coffeechain.models.entity.order.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    boolean existsByZaloTransactionId(String zaloTransactionId);
}
