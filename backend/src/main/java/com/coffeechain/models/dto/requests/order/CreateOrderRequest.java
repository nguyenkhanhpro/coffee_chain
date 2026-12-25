package com.coffeechain.models.dto.requests.order;

import com.coffeechain.models.enums.FulfillmentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotNull Long branchId,
        @NotNull FulfillmentType fulfillmentType,
        Long addressId,
        @NotEmpty @Size(max = 50) List<@Valid OrderItemRequest> items,
        Long userVoucherId,
        Boolean useWallet,
        @Size(max = 20) String customerPhone) {
}   // chỉ dùng khi nhân viên đặt hộ
