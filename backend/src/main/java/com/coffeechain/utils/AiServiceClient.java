package com.coffeechain.utils;

import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
public class AiServiceClient {
    public record SegmentRun(long runId, int customers) {}

    private final RestClient http;
    private final boolean enabled;

    public AiServiceClient(@Value("${app.ai-service.enabled:true}") boolean enabled,
                           @Value("${app.ai-service.base-url:http://localhost:8000}") String baseUrl,
                           @Value("${app.ai-service.key:}") String key,
                           @Value("${app.ai-service.timeout-ms:60000}") int timeoutMs) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(timeoutMs);
        RestClient.Builder b = RestClient.builder().baseUrl(baseUrl).requestFactory(f);
        if (!key.isBlank()) b.defaultHeader("X-Internal-Key", key);
        this.http = b.build();
        this.enabled = enabled;
    }

    /** Trả empty khi tắt tính năng hoặc service lỗi, để nơi gọi dùng bản quy tắc. */
    public Optional<SegmentRun> runSegments() {
        if (!enabled) return Optional.empty();
        try {
            Map<String, Object> m = http.post().uri("/segments/run").retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (m == null || m.get("runId") == null) return Optional.empty();
            return Optional.of(new SegmentRun(((Number) m.get("runId")).longValue(),
                    ((Number) m.getOrDefault("customers", 0)).intValue()));
        } catch (RuntimeException e) {
            log.warn("AI service không dùng được, chuyển sang phân khúc theo quy tắc: {}", e.getMessage());
            return Optional.empty();
        }
    }
}