package com.coffeechain.models.dto.responses.user;

import com.coffeechain.models.entity.User;

public record UserResponse(Long id, String phone, String fullName, String role,
                           Long branchId, String tier, boolean active) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getPhone(), u.getFullName(), u.getRole().getName(),
                u.getBranchId(), u.getTier() == null ? null : u.getTier().getName(), u.isActive());
    }
}

