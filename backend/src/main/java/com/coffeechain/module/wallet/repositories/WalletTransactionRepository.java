package com.coffeechain.module.wallet.repositories;

import com.coffeechain.models.entity.wallet.WalletTransaction;
import com.coffeechain.models.enums.WalletTransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface WalletTransactionRepository
        extends JpaRepository<WalletTransaction, Long>, JpaSpecificationExecutor<WalletTransaction> {

    // Mot don chi co toi da mot giao dich PAYMENT va mot REFUND: chong ghi trung khi xu ly lap
    boolean existsByOrderIdAndType(Long orderId, WalletTransactionType type);
}