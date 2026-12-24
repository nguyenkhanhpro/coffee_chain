package com.coffeechain.models.entity.voucher;

import com.coffeechain.models.enums.UserVoucherStatus;
import com.coffeechain.models.enums.VoucherSource;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity @Table(name = "user_vouchers")
@Getter @Setter @NoArgsConstructor
public class UserVoucher {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "voucher_id") private Voucher voucher;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private VoucherSource source;
    @Column(name = "campaign_id") private Long campaignId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private UserVoucherStatus status;
    @Column(name = "issued_at", nullable = false) private Instant issuedAt;
    @Column(name = "used_at") private Instant usedAt;

    @PrePersist void prePersist() {
        if (issuedAt == null) issuedAt = Instant.now();
        if (status == null) status = UserVoucherStatus.UNUSED;
    }
}
