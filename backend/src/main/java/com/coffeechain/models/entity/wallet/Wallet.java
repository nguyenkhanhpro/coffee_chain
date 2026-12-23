package com.coffeechain.models.entity.wallet;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Vi cua khach (VND). Chi nhan tien hoan va dung de thanh toan don sau: khong nap tu ngoai, khong rut ra.
 * DB co CHECK (balance >= 0). Chi sua so du qua WalletService (co khoa dong) de khong lech khi dong thoi.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "wallets")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false)
    private long balance;
}