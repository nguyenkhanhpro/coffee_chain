package com.coffeechain.module.wallet.repositories;

import com.coffeechain.models.entity.wallet.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByUserId(Long userId);

    /** SELECT ... FOR UPDATE: giao dich khac cung vi phai cho, nen so du khong bi lech khi hai don cung luc. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.userId = :userId")
    Optional<Wallet> findByUserIdForUpdate(@Param("userId") Long userId);

    /** Tao vi so du 0 neu chua co; an toan khi hai yeu cau cung luc (ON CONFLICT DO NOTHING). */
    @Modifying
    @Query(value = "INSERT INTO wallets (user_id) VALUES (:userId) ON CONFLICT (user_id) DO NOTHING",
            nativeQuery = true)
    int insertIfAbsent(@Param("userId") Long userId);
}