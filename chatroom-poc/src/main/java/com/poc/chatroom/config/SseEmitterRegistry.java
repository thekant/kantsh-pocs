package com.poc.chatroom.config;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Holds active SSE emitters per chatroom.
 * CopyOnWriteArrayList is safe for concurrent add/remove/iterate.
 */
@Component
public class SseEmitterRegistry {

    private final Map<String, List<SseEmitter>> emittersByRoom = new ConcurrentHashMap<>();

    public void register(String roomId, SseEmitter emitter) {
        emittersByRoom.computeIfAbsent(roomId, k -> new CopyOnWriteArrayList<>()).add(emitter);
    }

    public void remove(String roomId, SseEmitter emitter) {
        List<SseEmitter> list = emittersByRoom.get(roomId);
        if (list != null) list.remove(emitter);
    }

    public List<SseEmitter> getEmitters(String roomId) {
        return emittersByRoom.getOrDefault(roomId, List.of());
    }
}
