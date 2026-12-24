package com.coffeechain.models.dto.requests.point;

import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;

public record PointTransactionSearchRequest(
        @Pattern(regexp = "EARN|REDEEM|REVERT", message = "type chỉ nhận EARN, REDEEM hoặc REVERT") String type,
        LocalDate fromDate,
        LocalDate toDate,
        @Pattern(regexp = "id|createdAt|points", message = "sortBy chỉ nhận id, createdAt hoặc points") String sortBy,
        @Pattern(regexp = "(?i)asc|desc", message = "direction chỉ nhận asc hoặc desc") String direction
) {}