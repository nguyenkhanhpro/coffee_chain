package com.coffeechain.models.dto.requests.branches;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalTime;

/**
 * Cac truong text cua form-data. Anh gui rieng bang part "image".
 * openTime / closeTime dinh dang "HH:mm" (vd 07:00); @DateTimeFormat bat buoc,
 * neu khong Spring se parse theo locale (vd "7:00 AM") khi bind tu form.
 */
public record BranchRequest(
        @NotBlank(message = "{validation.notBlank}") @Size(max = 150, message = "{validation.size}") String name,
        @NotBlank(message = "{validation.notBlank}") @Size(max = 300, message = "{validation.size}") String address,
        @Size(max = 20, message = "{validation.size}") String phone,
        @DecimalMin(value = "-90", message = "{validation.decimalMin}") @DecimalMax(value = "90", message = "{validation.decimalMax}") Double latitude,
        @DecimalMin(value = "-180", message = "{validation.decimalMin}") @DecimalMax(value = "180", message = "{validation.decimalMax}") Double longitude,
        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime openTime,
        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime closeTime) {
}
