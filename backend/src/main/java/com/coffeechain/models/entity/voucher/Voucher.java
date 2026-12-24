package com.coffeechain.models.entity.voucher;

import com.coffeechain.models.enums.DiscountType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "vouchers")
@Getter
@Setter
@NoArgsConstructor
public class Voucher {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 50) private String code;
    @Enumerated(EnumType.STRING) @Column(name = "discount_type", nullable = false, length = 20) private DiscountType discountType;
    @Column(name = "discount_value", nullable = false) private Long discountValue;
    @Column(name = "min_order_value", nullable = false) private Long minOrderValue;
    @Column(name = "max_discount") private Long maxDiscount;
    @Column(name = "min_tier_id") private Long minTierId;
    @Column(name = "redeem_points") private Integer redeemPoints;
    @Column(name = "max_uses", nullable = false) private Integer maxUses;
    @Column(name = "used_count", nullable = false) private Integer usedCount;
    @Column(name = "start_at", nullable = false) private Instant startAt;
    @Column(name = "end_at", nullable = false) private Instant endAt;
    @Column(nullable = false) private Boolean active;
}