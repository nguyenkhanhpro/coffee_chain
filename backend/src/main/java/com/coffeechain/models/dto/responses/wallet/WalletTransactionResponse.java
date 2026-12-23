package com.coffeechain.models.dto.responses.wallet;

import com.coffeechain.models.entity.wallet.WalletTransaction;
import com.coffeechain.models.enums.WalletTransactionType;

import java.time.OffsetDateTime;

/** amount luon duong; REFUND la cong, PAYMENT la tru. */
public record WalletTransactionResponse(
        Long id, WalletTransactionType type, long amount, long balanceAfter,
        Long orderId, OffsetDateTime createdAt) {

    public static WalletTransactionResponse from(WalletTransaction t) {
        return new WalletTransactionResponse(t.getId(), t.getType(), t.getAmount(), t.getBalanceAfter(),
                t.getOrderId(), t.getCreatedAt());
    }
}
