package com.coffeechain.middleware;

public record AuthPrincipal(Long id, String role, Long branchId) {
    public boolean isOwner()   { return "OWNER".equals(role); }
    public boolean isManager() { return "MANAGER".equals(role); }
}
