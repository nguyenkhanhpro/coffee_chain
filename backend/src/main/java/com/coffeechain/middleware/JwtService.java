package com.coffeechain.middleware;

import com.coffeechain.models.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** JWT HS256 tối giản, chỉ dùng JDK. Token do chính backend ký và đọc. */
@Component
public class JwtService {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String HEADER =
            B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final Pattern SUB = Pattern.compile("\"sub\":\"(\\d+)\"");
    private static final Pattern EXP = Pattern.compile("\"exp\":(\\d+)");

    private final byte[] secret;
    private final long ttlSeconds;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.ttl-minutes:1440}") long ttlMinutes) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) {
            throw new IllegalStateException("app.jwt.secret phải dài từ 32 byte trở lên");
        }
        this.ttlSeconds = ttlMinutes * 60;
    }

    public String generate(User user) {
        long now = Instant.now().getEpochSecond();
        String payload = "{\"sub\":\"" + user.getId() + "\",\"role\":\"" + user.getRole().getName()
                + "\",\"iat\":" + now + ",\"exp\":" + (now + ttlSeconds) + "}";
        String data = HEADER + "." + B64.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return data + "." + B64.encodeToString(hmac(data));
    }

    public long expiresInSeconds() { return ttlSeconds; }

    /** Trả về id user nếu chữ ký đúng và token chưa hết hạn. */
    public Optional<Long> parseUserId(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }
            byte[] expected = hmac(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expected, B64D.decode(parts[2]))) {   // so sánh hằng thời gian
                return Optional.empty();
            }
            String payload = new String(B64D.decode(parts[1]), StandardCharsets.UTF_8);
            Matcher sub = SUB.matcher(payload);
            Matcher exp = EXP.matcher(payload);
            if (!sub.find() || !exp.find() || Long.parseLong(exp.group(1)) <= Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(Long.valueOf(sub.group(1)));
        } catch (IllegalArgumentException e) {          // Base64 sai hoặc số sai
            return Optional.empty();
        }
    }

    private byte[] hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không tính được chữ ký JWT", e);
        }
    }
}