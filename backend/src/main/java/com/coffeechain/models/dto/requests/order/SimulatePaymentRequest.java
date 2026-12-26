package com.coffeechain.models.dto.requests.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SimulatePaymentRequest(
        @NotNull Boolean success,
        @NotBlank @Size(max = 100)
        String transId)
{
}
