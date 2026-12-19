package com.coffeechain.models.dto.responses.role;

import com.coffeechain.models.entity.Role;

public record RoleResponse(Long id, String name) {
    public static RoleResponse from(Role r) { return new RoleResponse(r.getId(), r.getName()); }
}
