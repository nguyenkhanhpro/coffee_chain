package com.coffeechain.models.dto.responses.point;

import java.math.BigDecimal;

public record PointsResponse(Long balance, BigDecimal pointMultiplier) {}