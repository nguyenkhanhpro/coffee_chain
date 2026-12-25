package com.coffeechain.models.entity.order;

import com.coffeechain.models.enums.FulfillmentType;
import com.coffeechain.models.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class CustomerOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "branch_id", nullable = false) private Long branchId;
    @Enumerated(EnumType.STRING) @Column(name = "fulfillment_type", nullable = false, length = 20)
    private FulfillmentType fulfillmentType;
    @Column(name = "address_id") private Long addressId;
    @Column(nullable = false) private Long subtotal;
    @Column(name = "shipping_fee", nullable = false) private Long shippingFee;
    @Column(name = "voucher_discount", nullable = false) private Long voucherDiscount;
    @Column(name = "wallet_used", nullable = false) private Long walletUsed;
    @Column(name = "user_voucher_id") private Long userVoucherId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private OrderStatus status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "paid_at") private Instant paidAt;
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "cancelled_at") private Instant cancelledAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    // payable_amount là cột tự tính của DB, không map để tránh insert/update vào nó
    public long payable() { return subtotal + shippingFee - voucherDiscount - walletUsed; }

    @PrePersist
    void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}