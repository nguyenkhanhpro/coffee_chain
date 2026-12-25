package com.coffeechain.models.dto.requests.order;

import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record MyOrderSearchRequest(
        @Pattern(regexp = "PENDING_PAYMENT|PLACED|CONFIRMED|PREPARING|READY|DELIVERING|COMPLETED|CANCELLED|UNFULFILLABLE") String status,
        LocalDate fromDate, LocalDate toDate,
        @Pattern(regexp = "id|createdAt|subtotal") String sortBy,
        @Pattern(regexp = "(?i)asc|desc") String direction) {
}
