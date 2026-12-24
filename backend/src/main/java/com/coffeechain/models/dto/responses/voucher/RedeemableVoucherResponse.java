package com.coffeechain.models.dto.responses.voucher;

public record RedeemableVoucherResponse(VoucherResponse voucher, boolean eligible) {
}
