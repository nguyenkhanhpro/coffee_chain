package com.coffeechain.module.user.repositories;

import com.coffeechain.models.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletRepository extends JpaRepository<Wallet, Long> {}