package com.coffeechain.security;

import com.coffeechain.middleware.AuthPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/**
 * Giới hạn tần suất bằng Redis (cửa sổ cố định).
 * Là filter bean thường nên chạy SAU chuỗi Spring Security: lúc này đã biết người dùng.
 */
@Slf4j
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final StringRedisTemplate redis;

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;
    @Value("${app.rate-limit.window-seconds:60}")
    private int windowSeconds;
    @Value("${app.rate-limit.default-limit:120}")
    private int defaultLimit;
    @Value("${app.rate-limit.auth-limit:10}")
    private int authLimit;
    @Value("${app.rate-limit.exclude-prefixes:}")
    private String excludeRaw;

    public RateLimitFilter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        if (!enabled) return true;
        String path = request.getRequestURI();
        List<String> excludes = Arrays.stream(excludeRaw.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
        return excludes.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean authBucket = path.startsWith("/api/auth/");
        int limit = authBucket ? authLimit : defaultLimit;
        String subject = authBucket ? "ip:" + request.getRemoteAddr() : subject(request);

        long window = System.currentTimeMillis() / 1000 / windowSeconds;
        String key = "rl:" + (authBucket ? "auth" : "api") + ":" + subject + ":" + window;

        long count;
        try {
            Long c = redis.opsForValue().increment(key);
            count = c == null ? 0 : c;
            if (count == 1) {
                redis.expire(key, Duration.ofSeconds(windowSeconds + 1L));
            }
        } catch (RuntimeException ex) {
            log.warn("Rate limit bỏ qua vì Redis lỗi: {}", ex.getMessage());
            chain.doFilter(request, response);
            return;
        }

        long retryAfter = windowSeconds - (System.currentTimeMillis() / 1000 % windowSeconds);
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - count)));

        if (count > limit) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"status\":429,\"success\":false,"
                    + "\"message\":\"Bạn thao tác quá nhanh, vui lòng thử lại sau " + retryAfter + " giây\","
                    + "\"data\":null,\"errors\":null}");
            return;
        }
        chain.doFilter(request, response);
    }

    private String subject(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            Object p = auth.getPrincipal();
            if (p instanceof AuthPrincipal ap) return "u:" + ap.id();
            return "n:" + auth.getName();
        }
        return "ip:" + request.getRemoteAddr();
    }
}