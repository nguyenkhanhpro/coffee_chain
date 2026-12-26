package com.coffeechain.module.order.controller;

import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/dev/orders")
@ConditionalOnProperty(name = "app.zalo.mock-enabled", havingValue = "true")
@RequiredArgsConstructor
public class DevOrderTimeController {
    private final JdbcClient jdbc;
    private final ApiResponses responses;

    @OwnerOnly
    @PostMapping("/{id}/backdate-payment")
    public ApiResponse<Map<String, Object>> backdate(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "4") int minutes) {
        int n = jdbc.sql("UPDATE orders SET paid_at = paid_at - (:m * INTERVAL '1 minute') WHERE id = :id AND paid_at IS NOT NULL")
                .param("m", minutes).param("id", id).update();
        if (n == 0) throw new ResourceNotFoundException("order.notFound");
        return responses.ok(Map.of("orderId", id, "backdatedMinutes", minutes));
    }

    @OwnerOnly
    @PostMapping("/{id}/backdate-completion")
    public ApiResponse<Map<String, Object>> backdateCompletion(@PathVariable Long id,
                                                               @RequestParam(defaultValue = "40") int days) {
        int n = jdbc.sql("UPDATE orders SET completed_at = completed_at - (:d * INTERVAL '1 day') WHERE id = :id AND completed_at IS NOT NULL")
                .param("d", days).param("id", id).update();
        if (n == 0) throw new ResourceNotFoundException("order.notFound");
        return responses.ok(Map.of("orderId", id, "backdatedDays", days));
    }
}