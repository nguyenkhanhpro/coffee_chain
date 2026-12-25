package com.coffeechain.models.entity.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record OrderItemOption(
        @Column(name = "option_id") Long optionId,
        @Column(name = "extra_price") Long extraPrice) {}
