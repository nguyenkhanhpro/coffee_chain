package com.coffeechain.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.function.Supplier;

/** Cache JSON trên Redis. Redis lỗi hoặc ttl <= 0 thì tính thẳng từ CSDL (không bao giờ làm hỏng request). */
@Slf4j
@Component
public class JsonCache {

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    @Value("${app.cache.enabled:true}")
    private boolean enabled;

    public JsonCache(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    public <T> T get(String key, Duration ttl, TypeReference<T> type, Supplier<T> loader) {
        if (!enabled || ttl == null || ttl.isZero() || ttl.isNegative()) return loader.get();
        try {
            String json = redis.opsForValue().get(key);
            if (json != null) return mapper.readValue(json, type);
        } catch (RuntimeException e) {
            log.warn("Đọc cache lỗi ({}): {}", key, e.getMessage());
        }
        T value = loader.get();
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(value), ttl);
        } catch (RuntimeException e) {
            log.warn("Ghi cache lỗi ({}): {}", key, e.getMessage());
        }
        return value;
    }
}