package com.coffeechain.module.zaloOrder.controller;

import com.coffeechain.module.zaloOrder.services.ZaloPaymentService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.util.Map;

@RestController
@RequestMapping("/api/payments/zalo")
@RequiredArgsConstructor
public class ZaloCallbackController {
    private final ZaloPaymentService service;

    @PostMapping("/callback")
    public Map<String, Object> callback(@RequestBody JsonNode body, HttpServletRequest request) {
        return service.handleCallback(body, request.getRemoteAddr());
    }
}
