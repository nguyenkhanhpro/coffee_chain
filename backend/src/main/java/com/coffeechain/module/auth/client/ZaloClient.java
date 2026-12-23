package com.coffeechain.module.auth.client;

import com.coffeechain.exception.UnauthorizedException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;   // KHÔNG phải io.lettuce
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ZaloClient {

    private static final String ME_URL = "https://graph.zalo.me/v2.0/me?fields=id,name";
    private static final String PHONE_URL = "https://graph.zalo.me/v2.0/me/info";

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ZaloMe(String id, String name, Integer error) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PhoneData(String number) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PhoneResp(PhoneData data, Integer error) {}

    @Value("${app.zalo.mock-enabled:false}")
    private boolean mockEnabled;

    @Value("${app.zalo.secret-key:}")
    private String secretKey;

    private final RestClient rest = RestClient.create();

    public ZaloProfile me(String accessToken, String phoneCode) {
        // Mock: mock:<id>:<tên>:<sđt>   ví dụ mock:z123:Nguyen Van A:0901234567
        if (mockEnabled && accessToken.startsWith("mock:")) {
            String[] p = accessToken.split(":", 4);
            if (p.length < 4) throw new UnauthorizedException("auth.zalo.invalid");
            return new ZaloProfile(p[1], p[2], normalizePhone(p[3]));
        }

        ZaloMe me = rest.get().uri(ME_URL)
                .header("access_token", accessToken)
                .retrieve().body(ZaloMe.class);
        if (me == null || me.id() == null || (me.error() != null && me.error() != 0)) {
            throw new UnauthorizedException("auth.zalo.invalid");
        }

        PhoneResp ph = rest.get().uri(PHONE_URL)
                .header("access_token", accessToken)
                .header("code", phoneCode)
                .header("secret_key", secretKey)
                .retrieve().body(PhoneResp.class);
        if (ph == null || ph.data() == null || ph.data().number() == null) {
            throw new UnauthorizedException("auth.zalo.invalid");
        }
        return new ZaloProfile(me.id(), me.name(), normalizePhone(ph.data().number()));
    }

    /** Zalo trả 84987654321, hệ thống lưu 0987654321 cho khớp với số của nhân viên. */
    private static String normalizePhone(String raw) {
        String d = raw.replaceAll("\\D", "");
        return d.startsWith("84") ? "0" + d.substring(2) : d;
    }
}