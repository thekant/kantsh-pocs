# ChatRoom POC — WebSocket + SSE with Spring Boot

A minimal Spring Boot 3 project demonstrating two real-time communication patterns side-by-side.

---

## Quick Start

```bash
mvn spring-boot:run
# Open http://localhost:8080
```

### Users (in-memory)
| Username | Password | Role  |
|----------|----------|-------|
| admin    | admin    | ADMIN |
| user1    | user1    | USER  |
| user2    | user2    | USER  |

---

## Architecture Overview

```
                    ┌──────────────────────────────────────────────┐
                    │             Spring Boot App                  │
                    │                                              │
  Admin Browser ────┤─► WebSocketChatController                   │
  (STOMP/SockJS)    │   @MessageMapping("/app/chat/{roomId}")      │
                    │       │                                      │
                    │       ├── saves to H2 via JPA               │
                    │       ├── broadcasts to /topic/room/{id}     │◄── Admin WS subscription
                    │       └── fans out to SseEmitterRegistry     │
                    │                                              │
  User Browser  ────┤─► SseChatController                         │
  (SSE stream)      │   GET /api/sse/{roomId}                      │
                    │       └── SseEmitter added to registry       │
                    │                                              │
  User Browser  ────┤─► SseChatController                         │
  (HTTP POST)       │   POST /api/rooms/{roomId}/send              │
                    │       ├── saves to H2 via JPA               │
                    │       ├── fans out via SseEmitterRegistry    │◄── SSE subscribers
                    │       └── pushes to /topic/room/{id}         │◄── Admin WS
                    └──────────────────────────────────────────────┘
```

---

## Key Design Decisions

### WebSocket (Admin)
- Uses STOMP over SockJS (`/ws` endpoint)
- Admin subscribes to ALL room topics at once: `/topic/room/room-general`, etc.
- Admin sends messages via STOMP to `/app/chat/{roomId}`
- `WebSocketChatController` handles, persists, then broadcasts back + SSE fan-out

### SSE (Regular Users)
- Each user opens one `EventSource` per room (`GET /api/sse/{roomId}`)
- Server holds `SseEmitter` per connection in `SseEmitterRegistry` (thread-safe)
- When a user POSTs (`/api/rooms/{roomId}/send`), the server fans the message to:
  1. All SSE emitters for that room  
  2. The WebSocket topic (so admin sees it live)

### Why the admin uses WebSocket and users use SSE
| | WebSocket | SSE |
|---|---|---|
| Direction | Bi-directional | Server → Client only |
| Admin needs | Read ALL rooms + Write | ✓ |
| User needs | Read room events | ✓ |
| User posting | Via plain HTTP POST | simpler, stateless |

---

## Endpoints Reference

| Method | Path | Description |
|--------|------|-------------|
| GET | `/login` | Login page |
| GET | `/admin/dashboard` | Admin UI (ROLE_ADMIN) |
| GET | `/user/chatroom` | User UI (ROLE_USER) |
| WS | `/ws` | STOMP WebSocket endpoint |
| GET | `/api/sse/{roomId}` | SSE subscription stream |
| POST | `/api/rooms/{roomId}/send` | User sends message |
| GET | `/api/rooms/{roomId}/history` | Fetch past messages |
| GET | `/h2-console` | H2 DB console |

---

## Import into Eclipse

1. **File → Import → Existing Maven Projects**
2. Browse to the project root folder
3. Select `pom.xml` → Finish
4. Wait for M2E to download dependencies
5. Right-click project → **Run As → Spring Boot App**

Requires: **Eclipse 2023+** with **Spring Tools 4** plugin and **M2E (Maven Integration)**.
