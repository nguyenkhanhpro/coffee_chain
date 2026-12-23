package com.coffeechain.models.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Cau hinh mon theo chi nhanh. KHONG co dong nghia la mon dang ban o chi nhanh do voi gia goc
 * (dong chi duoc tao khi chi nhanh tuy chinh lan dau).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "branch_products")
public class BranchProduct {

    @EmbeddedId
    private BranchProductId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("branchId")
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("productId")
    @JoinColumn(name = "product_id")
    private Product product;

    // false = chi nhanh tat mon (an khoi thuc don cua khach)
    @Column(nullable = false)
    private boolean available = true;

    // null = dung gia goc products.base_price
    @Column(name = "price_override")
    private Long priceOverride;

    // true = tam het mon (van hien tren thuc don nhung khong dat duoc)
    @Column(name = "sold_out", nullable = false)
    private boolean soldOut = false;
}