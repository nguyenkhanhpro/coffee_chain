package com.coffeechain.models.dto.responses.menu;

import java.util.List;

public record BranchMenuResponse(Long branchId, String branchName, List<BranchMenuCategoryResponse> categories) {
}
