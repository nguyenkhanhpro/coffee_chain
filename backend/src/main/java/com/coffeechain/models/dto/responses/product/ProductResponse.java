package com.coffeechain.models.dto.responses.product;

import com.coffeechain.models.entity.Product;

public record ProductResponse(
        Long id, String name, String description, Long basePrice, String imageUrl,
        Long categoryId, String categoryName) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getBasePrice(),
                p.getImageUrl(), p.getCategory().getId(), p.getCategory().getName());
    }
}
