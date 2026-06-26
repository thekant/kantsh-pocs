package com.poc.chatroom.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String roomId;

    @Column(nullable = false)
    private String sender;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    // "USER" or "ADMIN"
    @Column(nullable = false)
    private String senderRole;

    public ChatMessage() {}

    public ChatMessage(String roomId, String sender, String content, String senderRole) {
        this.roomId = roomId;
        this.sender = sender;
        this.content = content;
        this.senderRole = senderRole;
        this.timestamp = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getRoomId() { return roomId; }
    public String getSender() { return sender; }
    public String getContent() { return content; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getSenderRole() { return senderRole; }

    public void setRoomId(String roomId) { this.roomId = roomId; }
    public void setSender(String sender) { this.sender = sender; }
    public void setContent(String content) { this.content = content; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }
}
