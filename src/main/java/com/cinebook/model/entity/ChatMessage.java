package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * ChatMessage — Lưu tin nhắn chat support giữa User và Staff
 */
@Entity
@Table(name = "chat_messages")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false, length = 100)
    private String roomId; // Format: "chat_{userId}" 

    @Column(name = "sender_name", nullable = false, columnDefinition = "NVARCHAR(50)")
    private String senderName;

    @Column(name = "sender_role", nullable = false, length = 10)
    private String senderRole; // USER hoặc STAFF

    @Column(nullable = false, columnDefinition = "NVARCHAR(MAX)")
    private String content;

    @CreationTimestamp
    @Column(name = "sent_at", updatable = false)
    private LocalDateTime sentAt;
}
