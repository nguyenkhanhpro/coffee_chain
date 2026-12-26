package com.coffeechain.module.order.realtime;

import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Giữ các kết nối SSE đang mở trên server này, nhóm theo chi nhánh. */
@Component
@EnableScheduling
public class OrderStreamHub {
    private static final long TIMEOUT_MS = 30 * 60 * 1000L;   // hết hạn thì client kết nối lại

    private final Map<Long, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long branchId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        emitters.computeIfAbsent(branchId, k -> ConcurrentHashMap.newKeySet()).add(emitter);
        Runnable remove = () -> remove(branchId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        send(branchId, emitter, SseEmitter.event().name("connected").data("ok"));
        return emitter;
    }

    public void deliver(OrderEvent event) {
        emitters.getOrDefault(event.branchId(), Set.of()).forEach(e ->
                send(event.branchId(), e, SseEmitter.event().name("order").data(event, MediaType.APPLICATION_JSON)));
    }

    /** Giữ kết nối không bị proxy đóng và dọn các kết nối đã chết. */
    @Scheduled(fixedDelay = 25_000)
    public void heartbeat() {
        emitters.forEach((branchId, set) ->
                set.forEach(e -> send(branchId, e, SseEmitter.event().comment("ping"))));
    }

    private void send(Long branchId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            synchronized (emitter) {
                emitter.send(event);
            }
        } catch (IOException | IllegalStateException e) {
            remove(branchId, emitter);
        }
    }

    private void remove(Long branchId, SseEmitter emitter) {
        Set<SseEmitter> set = emitters.get(branchId);
        if (set != null) set.remove(emitter);
    }
}