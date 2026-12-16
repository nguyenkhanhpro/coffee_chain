package com.coffeechain.models.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "branches")
public class Branch extends BaseEntity{

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 300)
    private String address;

    private Double latitude;
    private Double longitude;

    @Column(name = "open_time")
    private LocalTime openTime;

    @Column(name = "close_time")
    private LocalTime closeTime;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(length = 20)
    private String phone;
    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

}
