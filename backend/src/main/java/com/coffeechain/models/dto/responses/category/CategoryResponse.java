package com.coffeechain.models.dto.responses.category;
import com.coffeechain.models.entity.Category;
public record CategoryResponse(Long id, String name, boolean active) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.isActive());
    }
}