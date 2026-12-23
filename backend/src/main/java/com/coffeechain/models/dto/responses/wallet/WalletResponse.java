package com.coffeechain.models.dto.responses.wallet;


import com.coffeechain.models.entity.wallet.Wallet;

public record WalletResponse(Long userId, long balance) {

    public static WalletResponse from(Wallet w) {
        return new WalletResponse(w.getUserId(), w.getBalance());
    }
}