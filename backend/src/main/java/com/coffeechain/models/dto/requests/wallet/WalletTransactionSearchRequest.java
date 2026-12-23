package com.coffeechain.models.dto.requests.wallet;

import com.coffeechain.models.enums.WalletTransactionType;

import java.time.LocalDate;

/**
 * Bo loc lich su giao dich vi. Moi truong deu tuy chon; gui {} de lay tat ca.
 * fromDate / toDate (dang yyyy-MM-dd, theo gio Viet Nam, tinh ca ngay dau va ngay cuoi).
 * Phan trang va sap xep gui tren query: ?page=0&size=20&sort=createdAt,desc
 */
public record WalletTransactionSearchRequest(
        WalletTransactionType type,
        LocalDate fromDate,
        LocalDate toDate) {
}