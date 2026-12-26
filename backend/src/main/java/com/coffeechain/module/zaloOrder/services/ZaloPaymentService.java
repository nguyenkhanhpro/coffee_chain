package com.coffeechain.module.zaloOrder.services;

import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.responses.order.PaymentInfoResponse;
import com.coffeechain.models.entity.order.CustomerOrder;
import com.coffeechain.models.enums.OrderStatus;
import com.coffeechain.models.enums.PaymentOutcome;
import com.coffeechain.module.order.repositories.CustomerOrderRepository;
import com.coffeechain.module.order.services.OrderLifecycleService;
import com.coffeechain.utils.ZaloMac;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ZaloPaymentService {

    private static final Pattern ORDER_ID = Pattern.compile("\"orderId\"\\s*:\\s*(\\d+)");

    private final CustomerOrderRepository orders;
    private final OrderLifecycleService lifecycle;

    @Value("${app.zalo.private-key:}") private String privateKey;
    @Value("${app.zalo.app-id:}") private String appId;
    @Value("${app.zalo.callback-allowed-ips:}") private List<String> allowedIps;

    /** Mini App dùng kết quả này để gọi Payment.createOrder (mac phải tính ở server). */
    @Transactional(readOnly = true)
    public PaymentInfoResponse paymentInfo(Long userId, Long orderId) {
        CustomerOrder o = orders.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("order.notFound"));
        if (o.getStatus() != OrderStatus.PENDING_PAYMENT || o.payable() <= 0)
            throw new ConflictException("order.payment.notRequired");
        requireKey();

        long amount = o.payable();
        String desc = "Thanh toán đơn #" + o.getId();
        String extradata = "{\"orderId\":" + o.getId() + "}";
        String item = "[{\"id\":\"order-" + o.getId() + "\",\"amount\":" + amount + "}]";
        // Khóa xếp theo thứ tự chữ cái: amount, desc, extradata, item (đúng tài liệu createOrder)
        String mac = ZaloMac.hmacSha256Hex(privateKey,
                "amount=" + amount + "&desc=" + desc + "&extradata=" + extradata + "&item=" + item);
        return new PaymentInfoResponse(amount, desc, item, extradata, mac);
    }

    /** Xử lý webhook của Zalo Checkout SDK. Luôn trả JSON {returnCode, returnMessage}. */
    public Map<String, Object> handleCallback(JsonNode body, String remoteIp) {
        requireKey();
        if (!allowedIps.isEmpty() && !allowedIps.contains(remoteIp)) return result(-1, "ip not allowed");

        JsonNode data = body.get("data");
        if (data == null || !data.isObject()) return result(-1, "invalid body");
        if (!appId.isBlank() && !appId.equals(text(data, "appId"))) return result(-1, "invalid appId");

        // mac: appId, amount, description, orderId, message, resultCode, transId (đúng thứ tự tài liệu)
        String macData = Stream.of("appId", "amount", "description", "orderId", "message", "resultCode", "transId")
                .map(k -> k + "=" + text(data, k)).collect(Collectors.joining("&"));
        if (!ZaloMac.safeEquals(ZaloMac.hmacSha256Hex(privateKey, macData), body.path("mac").asText("")))
            return result(-1, "invalid mac");

        // overallMac: mọi khóa trong data, xếp tăng dần. Bắt buộc vì ta lấy id đơn từ extradata.
        TreeMap<String, String> sorted = new TreeMap<>();
        data.properties().forEach(e -> sorted.put(e.getKey(), e.getValue().asText()));
        String all = sorted.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("&"));
        if (!ZaloMac.safeEquals(ZaloMac.hmacSha256Hex(privateKey, all), body.path("overallMac").asText("")))
            return result(-1, "invalid overallMac");

        String extra = URLDecoder.decode(text(data, "extradata"), StandardCharsets.UTF_8);
        Matcher m = ORDER_ID.matcher(extra);
        if (!m.find()) return result(-1, "missing orderId");

        PaymentOutcome out = lifecycle.settlePayment(Long.parseLong(m.group(1)), text(data, "transId"),
                data.path("amount").asLong(), data.path("resultCode").asInt() == 1);
        return switch (out) {
            case PAID, REFUNDED_TO_WALLET, FAILED_RECORDED -> result(1, "success");
            case DUPLICATE -> result(2, "duplicate");
            case ORDER_NOT_FOUND, AMOUNT_MISMATCH -> result(-1, out.name());
        };
    }

    private void requireKey() {
        if (privateKey.isBlank()) throw new IllegalStateException("app.zalo.private-key chưa được cấu hình");
    }

    private static String text(JsonNode n, String key) { return n.path(key).asText(); }

    private static Map<String, Object> result(int code, String message) {
        return Map.of("returnCode", code, "returnMessage", message);
    }
}
