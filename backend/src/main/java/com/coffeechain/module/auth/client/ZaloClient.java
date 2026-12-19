package com.coffeechain.module.auth.client;

import com.coffeechain.exception.UnauthorizedException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ZaloClient {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ZaloMe(Integer error, String message, String id, String name) {}

    private final RestClient rest = RestClient.builder().baseUrl("https://graph.zalo.me").build();

    @Value("${app.zalo.mock-enabled:false}")
    private boolean mockEnabled;

    public ZaloProfile me(String accessToken) {
        // Chỉ để test Postman: accessToken = "mock:<zaloId>:<tên>"
        if (mockEnabled && accessToken.startsWith("mock:")) {
            String[] p = accessToken.split(":", 3);
            if (p.length >= 2 && !p[1].isBlank()) {
                return new ZaloProfile(p[1], p.length > 2 ? p[2] : "Khách thử");
            }
        }
        try {
            ZaloMe me = rest.get().uri("/v2.0/me?fields=id,name")
                    .header("access_token", accessToken)
                    .retrieve().body(ZaloMe.class);
            // Zalo trả HTTP 200 kèm {"error": -216, ...} khi token sai
            if (me == null || (me.error() != null && me.error() != 0) || me.id() == null) {
                throw new UnauthorizedException("auth.zalo.invalid");
            }
            return new ZaloProfile(me.id(), me.name());
        } catch (RestClientException e) {
            throw new UnauthorizedException("auth.zalo.invalid");
        }
    }
}