package com.coffeechain.models.dto.requests.voucher;

import jakarta.validation.constraints.NotNull;

public record RedeemVoucherRequest(@NotNull Long voucherId) {
}
