package com.coffeechain.models.dto.responses.order;

public record PaymentInfoResponse(
        long amount,
        String desc,
        String item,
        String extradata,
        String mac
) {}
