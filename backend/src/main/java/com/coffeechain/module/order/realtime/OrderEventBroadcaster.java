package com.coffeechain.module.order.realtime;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventBroadcaster {
    private static final String CHANNEL = "orders.events";

    private final StringRedisTemplate redis;
    private final RedisConnectionFactory connectionFactory;
    private final ObjectMapper mapper;
    private final OrderStreamHub hub;

    private volatile RedisMessageListenerContainer container;

    /** Tự quản lý subscriber để Redis chết lúc khởi động cũng không làm app dừng (NF18). */
    @Scheduled(initialDelay = 0, fixedDelay = 15_000)
    public void ensureSubscribed() {
        if (container != null) return;   // container đã chạy sẽ tự kết nối lại khi Redis hồi phục
        RedisMessageListenerContainer c = new RedisMessageListenerContainer();
        try {
            c.setConnectionFactory(connectionFactory);
            c.addMessageListener((message, pattern) -> hub.deliver(mapper.readValue(
                            new String(message.getBody(), StandardCharsets.UTF_8), OrderEvent.class)),
                    new ChannelTopic(CHANNEL));
            c.afterPropertiesSet();
            c.start();
            container = c;
        } catch (RuntimeException e) {
            log.warn("Chưa subscribe được Redis, sẽ thử lại: {}", e.getMessage());
            destroy(c);
        }
    }

    /** Chỉ phát sau khi transaction commit, để nhân viên không thấy đơn bị rollback. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OrderEvent event) {
        try {
            RedisMessageListenerContainer c = container;
            if (c != null && c.isListening()) {
                redis.convertAndSend(CHANNEL, mapper.writeValueAsString(event));
                return;
            }
        } catch (RuntimeException e) {
            log.warn("Redis lỗi, phát trực tiếp đơn {}: {}", event.orderId(), e.getMessage());
        }
        hub.deliver(event);
    }

    @PreDestroy
    public void shutdown() {
        if (container != null) destroy(container);
    }

    private void destroy(RedisMessageListenerContainer c) {
        try {
            c.destroy();
        } catch (Exception e) {
            log.debug("Không đóng được Redis listener", e);
        }
    }
}