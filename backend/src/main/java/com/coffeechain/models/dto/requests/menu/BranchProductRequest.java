package com.coffeechain.models.dto.requests.menu;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Trang thai day du cua mot mon tai chi nhanh (PUT = thay the toan bo, khong phai cap nhat tung phan).
 * Client lay trang thai hien tai tu GET /menu roi gui lai day du, vd bao het mon: giu nguyen 2 truong con lai.
 */
public record BranchProductRequest(
        @NotNull Boolean available,         // false = tat mon khoi thuc don cua khach
        @NotNull Boolean soldOut,           // true = bao het mon
        @Min(0) Long priceOverride) {       // null = dung gia goc cua san pham
}
