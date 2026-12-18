package com.coffeechain.models.entity;
import jakarta.persistence.*;
import lombok.*;
@Entity
@Table(name = "option_groups")
@Getter @Setter
public class OptionGroup {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "is_required", nullable = false)
    private boolean required = false;

    @Column(name = "max_choices", nullable = false)
    private int maxChoices = 1;

    @Column(nullable = false)
    private boolean active = true;
}