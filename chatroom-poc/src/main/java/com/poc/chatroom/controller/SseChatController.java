package com.poc.chatroom.controller;

import com.poc.chatroom.config.SseEmitterRegistry;
import com.poc.chatroom.model.ChatMessage;
import com.poc.chatroom.repository.ChatMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * SSE Controller.
 *
 * GET /api/sse/{roomId} — subscribe to a room's event stream POST
 * /api/rooms/{roomId}/send — regular user sends a message to a room GET
 * /api/rooms/{roomId}/history — fetch past messages for a room
 */
@RestController
@RequestMapping("/api")
public class SseChatController {

	// Keep SSE connections alive for up to 1 hour (POC)
	private static final long SSE_TIMEOUT_MS = 60 * 60 * 1000L;

	@Autowired
	private SseEmitterRegistry sseRegistry;

	@Autowired
	private ChatMessageRepository messageRepository;

	@Autowired
	private SimpMessagingTemplate messagingTemplate;

	// -----------------------------------------------------------------------
	// SSE subscription endpoint
	// -----------------------------------------------------------------------

	/**
	 * A client subscribes to this endpoint to receive real-time messages for a
	 * specific room via Server-Sent Events.
	 */
	@GetMapping(value = "/sse/{roomId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter subscribe(@PathVariable String roomId, Principal principal) {

		SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
		sseRegistry.register(roomId, emitter);

		// Clean up on disconnect / timeout / error
		emitter.onCompletion(() -> sseRegistry.remove(roomId, emitter));
		emitter.onTimeout(() -> sseRegistry.remove(roomId, emitter));
		emitter.onError(e -> sseRegistry.remove(roomId, emitter));

		// Send a "connected" confirmation event
		try {
			emitter.send(SseEmitter.event().name("connected")
					.data("{\"roomId\":\"" + roomId + "\",\"user\":\"" + principal.getName() + "\"}"));
		} catch (IOException e) {
			emitter.completeWithError(e);
		}

		return emitter;
	}

	// -----------------------------------------------------------------------
	// Regular user sends a message via POST (NOT WebSocket)
	// -----------------------------------------------------------------------

	/**
	 * Regular users POST their messages here. The message is persisted and then
	 * fanned out: - to all SSE subscribers of the room - to the WebSocket topic so
	 * the admin dashboard sees it live
	 */
	@PostMapping("/rooms/{roomId}/send")
	public ResponseEntity<Map<String, String>> sendMessage(@PathVariable String roomId,
			@RequestBody Map<String, String> body, Principal principal) {

		String content = body.get("content");
		if (content == null || content.isBlank()) {
			return ResponseEntity.badRequest().body(Map.of("error", "content is required"));
		}

		String sender = principal.getName();

		// Persist
		ChatMessage msg = new ChatMessage(roomId, sender, content, "USER");
		messageRepository.save(msg);

		Map<String, String> broadcast = Map.of("sender", sender, "content", content, "roomId", roomId, "senderRole",
				"USER", "timestamp", msg.getTimestamp().toString());

		// 1. Fan out to SSE subscribers
		fanOutToSse(roomId, broadcast);

		// 2. Push to WebSocket topic so admin sees it on the dashboard
		messagingTemplate.convertAndSend("/topic/room/" + roomId, broadcast);

		return ResponseEntity.ok(Map.of("status", "sent", "roomId", roomId));
	}

	// -----------------------------------------------------------------------
	// History endpoint (used on page load to show past messages)
	// -----------------------------------------------------------------------

	@GetMapping("/rooms/{roomId}/history")
	public List<ChatMessage> getHistory(@PathVariable String roomId) {
		return messageRepository.findByRoomIdOrderByTimestampAsc(roomId);
	}

	// -----------------------------------------------------------------------
	// Helpers
	// -----------------------------------------------------------------------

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

	private String toJson(Map<String, String> map) {
		StringBuilder sb = new StringBuilder("{");
		map.forEach((k, v) -> sb.append("\"").append(k).append("\":\"").append(v).append("\","));
		if (sb.charAt(sb.length() - 1) == ',')
			sb.deleteCharAt(sb.length() - 1);
		sb.append("}");
		return sb.toString();
	}
}
