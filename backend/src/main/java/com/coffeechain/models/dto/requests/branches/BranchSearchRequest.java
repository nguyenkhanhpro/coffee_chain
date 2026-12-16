package com.coffeechain.models.dto.requests.branches;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

/**
 * Bo loc tim chi nhanh. Moi truong deu tuy chon; gui {} de lay tat ca.
 * Chi tim trong cac chi nhanh dang hoat dong (active = true).
 * Thong bao loi nam trong messages*.properties (khoa dang {validation.xxx}).
 */
public record BranchSearchRequest(
        @Size(max = 100, message = "{validation.size}") String keyword,
        LocalTime openAt,

        @DecimalMin(value = "-90", message = "{validation.decimalMin}") @DecimalMax(value = "90", message = "{validation.decimalMax}") Double lat,
        @DecimalMin(value = "-180", message = "{validation.decimalMin}") @DecimalMax(value = "180", message = "{validation.decimalMax}") Double lng,
        @DecimalMin(value = "0", inclusive = false, message = "{validation.radius.positive}")
        Double radiusKm,

        @Pattern(regexp = "id|name|createdAt", message = "{validation.search.sortBy}")
        String sortBy,
        @Pattern(regexp = "(?i)asc|desc", message = "{validation.search.direction}")
        String direction
) {
}
