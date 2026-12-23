package com.coffeechain.models.dto.responses.menu;


import java.util.List;

public record BranchMenuCategoryResponse(Long id, String name, List<BranchMenuItemResponse> products) {
}