package com.coffeechain.module.wallet.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ConflictException;
import com.coffeechain.models.dto.requests.wallet.WalletTransactionSearchRequest;
import com.coffeechain.models.dto.responses.wallet.WalletResponse;
import com.coffeechain.models.dto.responses.wallet.WalletTransactionResponse;
import com.coffeechain.models.entity.wallet.Wallet;
import com.coffeechain.models.entity.wallet.WalletTransaction;
import com.coffeechain.models.enums.WalletTransactionType;
import com.coffeechain.module.wallet.repositories.WalletRepository;
import com.coffeechain.module.wallet.repositories.WalletTransactionRepository;
import com.coffeechain.module.wallet.repositories.WalletTransactionSpecifications;
import com.coffeechain.module.wallet.services.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    // Ngay trong bo loc tinh theo gio Viet Nam
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;

    @Override
    @Transactional
    public WalletResponse getMyWallet(Long userId) {
        return WalletResponse.from(getOrCreate(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public WalletResponse getWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .map(WalletResponse::from)
                .orElseGet(() -> new WalletResponse(userId, 0L));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WalletTransactionResponse> searchTransactions(
            Long userId, WalletTransactionSearchRequest request, Pageable pageable) {
        if (request.fromDate() != null && request.toDate() != null && request.fromDate().isAfter(request.toDate())) {
            throw new BadRequestException("wallet.search.dateRange");
        }
        Wallet wallet = walletRepository.findByUserId(userId).orElse(null);
        if (wallet == null) {
            return Page.empty(pageable);
        }
        OffsetDateTime from = request.fromDate() == null ? null
                : request.fromDate().atStartOfDay(ZONE).toOffsetDateTime();
        OffsetDateTime toExclusive = request.toDate() == null ? null
                : request.toDate().plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();

        var spec = WalletTransactionSpecifications.matching(wallet.getId(), request.type(), from, toExclusive);
        return transactionRepository.findAll(spec, pageable).map(WalletTransactionResponse::from);
    }

    @Override
    @Transactional
    public void createIfAbsent(Long userId) {
        walletRepository.insertIfAbsent(userId);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public WalletTransactionResponse debit(Long userId, long amount, Long orderId) {
        requirePositive(amount);
        // Khong co vi nghia la so du 0, khong du de tru
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new BadRequestException("wallet.insufficientBalance"));
        requireNoDuplicate(orderId, WalletTransactionType.PAYMENT);
        if (wallet.getBalance() < amount) {
            throw new BadRequestException("wallet.insufficientBalance");
        }
        wallet.setBalance(wallet.getBalance() - amount);
        return record(wallet, WalletTransactionType.PAYMENT, amount, orderId);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public WalletTransactionResponse refund(Long userId, long amount, Long orderId) {
        requirePositive(amount);
        Wallet wallet = lockOrCreate(userId);
//        requireNoDuplicate(orderId, WalletTransactionType.REFUND);
        wallet.setBalance(Math.addExact(wallet.getBalance(), amount));
        return record(wallet, WalletTransactionType.REFUND, amount, orderId);
    }

    private Wallet getOrCreate(Long userId) {
        return walletRepository.findByUserId(userId).orElseGet(() -> {
            walletRepository.insertIfAbsent(userId);
            return walletRepository.findByUserId(userId)
                    .orElseThrow(() -> new IllegalStateException("Khong tao duoc vi cho user " + userId));
        });
    }

    private Wallet lockOrCreate(Long userId) {
        return walletRepository.findByUserIdForUpdate(userId).orElseGet(() -> {
            walletRepository.insertIfAbsent(userId);
            return walletRepository.findByUserIdForUpdate(userId)
                    .orElseThrow(() -> new IllegalStateException("Khong tao duoc vi cho user " + userId));
        });
    }

    // Ghi dong lich su kem so du sau giao dich; so du cua wallet duoc luu khi giao dich commit (dirty checking)
    private WalletTransactionResponse record(Wallet wallet, WalletTransactionType type, long amount, Long orderId) {
        WalletTransaction txn = new WalletTransaction();
        txn.setWalletId(wallet.getId());
        txn.setOrderId(orderId);
        txn.setType(type);
        txn.setAmount(amount);
        txn.setBalanceAfter(wallet.getBalance());
        return WalletTransactionResponse.from(transactionRepository.save(txn));
    }

    private void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("So tien phai lon hon 0, nhan duoc: " + amount);
        }
    }

    private void requireNoDuplicate(Long orderId, WalletTransactionType type) {
        if (orderId != null && transactionRepository.existsByOrderIdAndType(orderId, type)) {
            throw new ConflictException("wallet.transaction.duplicate");
        }
    }
}