package com.coffeechain.models.dto.requests.voucher;

import jakarta.validation.constraints.Pattern;

public record VoucherSearchRequest(
        String searchText,
        @Pattern(regexp = "PERCENT|FIXED") String discountType,
        Boolean active,
        @Pattern(regexp = "UPCOMING|RUNNING|ENDED") String state,
        Boolean redeemable,
        @Pattern(regexp = "id|code|startAt|endAt|usedCount") String sortBy,
        @Pattern(regexp = "(?i)asc|desc") String direction) {
}
