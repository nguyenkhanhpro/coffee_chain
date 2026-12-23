package com.coffeechain.module.wallet.services;

import com.coffeechain.models.dto.requests.wallet.WalletTransactionSearchRequest;
import com.coffeechain.models.dto.responses.wallet.WalletResponse;
import com.coffeechain.models.dto.responses.wallet.WalletTransactionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WalletService {

    /** So du cua chinh khach; tao vi (so du 0) neu chua co. */
    WalletResponse getMyWallet(Long userId);

    /** So du cua mot khach bat ky (nhan vien xem). Khong tao vi: chua co vi thi so du 0. */
    WalletResponse getWallet(Long userId);

    /** Lich su giao dich cua khach, co loc theo loai va khoang ngay. */
    Page<WalletTransactionResponse> searchTransactions(Long userId, WalletTransactionSearchRequest request,
                                                       Pageable pageable);

    /** Goi khi tao khach moi (neu muon co vi san). Khong loi neu vi da ton tai. */
    void createIfAbsent(Long userId);

    /**
     * Tru tien vi de thanh toan don (PAYMENT). DUNG NOI BO cho module don hang.
     * Phai goi ben trong mot giao dich (propagation MANDATORY) de tru vi va ghi don hang cung thanh cong hoac cung that bai.
     * Nem BadRequestException("wallet.insufficientBalance") neu khong du so du;
     * ConflictException("wallet.transaction.duplicate") neu don nay da co giao dich PAYMENT.
     */
    WalletTransactionResponse debit(Long userId, long amount, Long orderId);

    /**
     * Cong tien vao vi (REFUND) khi huy don / don khong thuc hien duoc. DUNG NOI BO, MANDATORY nhu debit.
     * Tao vi neu chua co. Nem ConflictException neu don nay da duoc hoan.
     */
    WalletTransactionResponse refund(Long userId, long amount, Long orderId);
}