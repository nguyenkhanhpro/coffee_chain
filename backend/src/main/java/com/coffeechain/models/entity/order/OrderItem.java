package com.coffeechain.models.entity.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id") private CustomerOrder order;
    @Column(name = "product_id", nullable = false) private Long productId;
    @Column(nullable = false) private Integer quantity;
    @Column(name = "unit_price", nullable = false) private Long unitPrice;
    @Column(length = 255) private String note;

    @ElementCollection
    @CollectionTable(name = "order_item_options", joinColumns = @JoinColumn(name = "order_item_id"))
    private List<OrderItemOption> options = new ArrayList<>();
}
