package com.coffeechain.models.dto.requests.membership;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record MembershipTierRequest(
        @NotBlank @Size(max = 50) String name,
        @NotNull @Min(0) Long spendingThreshold,
        @NotNull @DecimalMin("0.01") @DecimalMax("99.99") @Digits(integer = 2, fraction = 2) BigDecimal pointMultiplier,
        @Size(max = 1000) String benefits
) {}