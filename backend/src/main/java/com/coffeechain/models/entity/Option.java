package com.coffeechain.models.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "options")
@Getter
@Setter
public class Option {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id")
    private OptionGroup group;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "extra_price", nullable = false)
    private Long extraPrice = 0L;

    @Column(nullable = false)
    private boolean active = true;
}
