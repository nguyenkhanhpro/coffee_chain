package com.coffeechain.models.dto.requests.order;

import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record StaffOrderSearchRequest(
        Long branchId, Long userId,
        @Pattern(regexp = "PENDING_PAYMENT|PLACED|CONFIRMED|PREPARING|READY|DELIVERING|COMPLETED|CANCELLED|UNFULFILLABLE") String status,
        @Pattern(regexp = "PICKUP|DELIVERY") String fulfillmentType,
        LocalDate fromDate, LocalDate toDate,
        @Pattern(regexp = "id|createdAt|subtotal") String sortBy,
        @Pattern(regexp = "(?i)asc|desc") String direction) {
}
