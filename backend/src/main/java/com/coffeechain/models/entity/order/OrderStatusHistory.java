package com.coffeechain.models.entity.order;

import com.coffeechain.models.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "order_status_history")
@Getter
@Setter
@NoArgsConstructor
public class OrderStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "order_id", nullable = false) private Long orderId;
    @Enumerated(EnumType.STRING) @Column(name = "from_status", length = 30) private OrderStatus fromStatus;
    @Enumerated(EnumType.STRING) @Column(name = "to_status", nullable = false, length = 30) private OrderStatus toStatus;
    @Column(name = "changed_by") private Long changedBy;
    @Column(name = "changed_at", nullable = false) private Instant changedAt;

    @PrePersist void prePersist() { if (changedAt == null) changedAt = Instant.now(); }
}
