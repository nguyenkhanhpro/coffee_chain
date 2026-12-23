package com.coffeechain.models.dto.requests.address;

import jakarta.validation.constraints.*;

public record AddressRequest(
        @NotBlank @Size(max = 150) String recipientName,
        @NotBlank @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại không hợp lệ") String phone,
        @NotBlank @Size(max = 300) String addressLine,
        @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        Boolean makeDefault
) {}