package com.coffeechain.module.zaloOrder.controller;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.order.SimulatePaymentRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.enums.PaymentOutcome;
import com.coffeechain.module.order.services.OrderLifecycleService;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;
@RestController
@RequestMapping("/api/dev/orders")
@ConditionalOnProperty(prefix = "app.zalo", name = "mock-enabled", havingValue = "true")
@OwnerOnly
@RequiredArgsConstructor
public class DevOrderController {
    private final OrderLifecycleService lifecycle;
    private final ApiResponses responses;

    @PostMapping("/expire-pending")
    public ApiResponse<Map<String, Integer>> expire(@RequestParam(defaultValue = "0") @Min(0) long olderThanMinutes) {
        return responses.ok(Map.of("expired", lifecycle.expirePending(Duration.ofMinutes(olderThanMinutes))));
    }

    @PostMapping("/{id}/simulate-payment")
    public ApiResponse<Map<String, String>> simulate(@PathVariable Long id, @Valid @RequestBody SimulatePaymentRequest r) {
        PaymentOutcome out = lifecycle.simulatePayment(id, r.transId(), r.success());
        if (out == PaymentOutcome.ORDER_NOT_FOUND) throw new ResourceNotFoundException("order.notFound");
        return responses.ok(Map.of("outcome", out.name()));
    }
}
