package com.coffeechain.models.dto.responses.voucher;

import com.coffeechain.models.enums.UserVoucherStatus;
import com.coffeechain.models.enums.VoucherSource;

import java.time.Instant;

public record UserVoucherResponse(Long id, VoucherSource source, UserVoucherStatus status, boolean usable,
                                  Instant issuedAt, Instant usedAt, VoucherResponse voucher) {
}
