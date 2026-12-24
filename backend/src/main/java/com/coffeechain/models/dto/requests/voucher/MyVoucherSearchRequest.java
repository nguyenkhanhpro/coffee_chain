package com.coffeechain.models.dto.requests.voucher;

import jakarta.validation.constraints.Pattern;

public record MyVoucherSearchRequest(
        @Pattern(regexp = "UNUSED|USED|EXPIRED") String status,
        @Pattern(regexp = "id|issuedAt|usedAt") String sortBy,
        @Pattern(regexp = "(?i)asc|desc") String direction) {
}
