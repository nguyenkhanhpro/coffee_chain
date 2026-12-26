package com.coffeechain.utils;

import com.coffeechain.module.order.services.OrderLifecycleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpiryJob {
    private final OrderLifecycleService lifecycle;

    @Value("${app.order.payment-timeout-minutes:15}") private long timeoutMinutes;

    @Scheduled(fixedDelayString = "${app.order.expire-check-ms:60000}")
    public void run() {
        int n = lifecycle.expirePending(Duration.ofMinutes(timeoutMinutes));
        if (n > 0) log.info("Đã hủy {} đơn quá hạn thanh toán", n);
    }
}
