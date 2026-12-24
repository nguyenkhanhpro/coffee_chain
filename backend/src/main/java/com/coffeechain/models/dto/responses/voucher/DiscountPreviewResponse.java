package com.coffeechain.models.dto.responses.voucher;

public record DiscountPreviewResponse(Long userVoucherId, long orderAmount, long discount, long payable) {
}
