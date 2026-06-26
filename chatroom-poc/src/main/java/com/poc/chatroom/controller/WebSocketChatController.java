package com.poc.chatroom.controller;

import com.poc.chatroom.config.SseEmitterRegistry;
import com.poc.chatroom.model.ChatMessage;
import com.poc.chatroom.repository.ChatMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.security.Principal;
import java.util.Map;

/**
 * WebSocket Controller (STOMP over SockJS).
 *
 * Admin connects via WebSocket and sends messages to a specific room.
 * Flow:  Admin browser  --STOMP /app/chat/{roomId}-->  here  --> /topic/room/{roomId}
 *        Also fans out to SSE subscribers of the same room.
 */
@Controller
public class WebSocketChatController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private ChatMessageRepository messageRepository;

    @Autowired
    private SseEmitterRegistry sseRegistry;

    /**
     * Receives a chat message from admin for a given room.
     * Payload is a simple JSON: { "content": "hello" }
     */
    @MessageMapping("/chat/{roomId}")
    public void handleAdminMessage(@DestinationVariable String roomId,
                                    @Payload Map<String, String> payload,
                                    Principal principal) {

        String content = payload.get("content");
        if (content == null || content.isBlank()) return;

        String sender = principal.getName();

        // Persist to H2
        ChatMessage msg = new ChatMessage(roomId, sender, content, "ADMIN");
        messageRepository.save(msg);

        // Build a broadcast payload
        Map<String, String> broadcast = Map.of(
            "sender", sender,
            "content", content,
            "roomId", roomId,
            "senderRole", "ADMIN",
            "timestamp", msg.getTimestamp().toString()
        );

        // 1. Broadcast via WebSocket topic (admin's own UI listens here too)
        messagingTemplate.convertAndSend("/topic/room/" + roomId, broadcast);

        // 2. Also push to SSE subscribers of this room (regular users)
        fanOutToSse(roomId, broadcast);
    }

    private void fanOutToSse(String roomId, Map<String, String> data) {
        String json = toJson(data);
        for (SseEmitter emitter : sseRegistry.getEmitters(roomId)) {
            try {
                emitter.send(SseEmitter.event().name("message").data(json));
            } catch (IOException e) {
                sseRegistry.remove(roomId, emitter);
            }
        }
    }

    // Minimal JSON serialiser — avoids pulling Jackson manually (it's on classpath via Spring Web anyway)
    private String toJson(Map<String, String> map) {
        StringBuilder sb = new StringBuilder("{");
        map.forEach((k, v) -> sb.append("\"").append(k).append("\":\"").append(v).append("\","));
        if (sb.charAt(sb.length() - 1) == ',') sb.deleteCharAt(sb.length() - 1);
        sb.append("}");
        return sb.toString();
    }
}
