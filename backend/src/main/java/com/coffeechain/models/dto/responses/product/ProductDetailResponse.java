package com.coffeechain.models.dto.responses.product;

import com.coffeechain.models.entity.Product;

import java.util.List;

public record ProductDetailResponse(
        Long id, String name, String description, Long basePrice, String imageUrl, boolean active,
        Long categoryId, String categoryName, List<OptionGroupSummary> optionGroups) {

    public record OptionGroupSummary(Long id, String name) {}

    public static ProductDetailResponse from(Product p) {
        return new ProductDetailResponse(p.getId(), p.getName(), p.getDescription(), p.getBasePrice(),
                p.getImageUrl(), p.isActive(), p.getCategory().getId(), p.getCategory().getName(),
                p.getOptionGroups().stream()
                        .map(g -> new OptionGroupSummary(g.getId(), g.getName()))
                        .toList());
    }
}
