package com.coffeechain.models.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/** Khoa chinh kep (branch_id, product_id) cua bang branch_products. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class BranchProductId implements Serializable {

    @Column(name = "branch_id")
    private Long branchId;

    @Column(name = "product_id")
    private Long productId;
}