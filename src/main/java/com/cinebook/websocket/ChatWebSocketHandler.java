package com.cinebook.websocket;

import com.cinebook.model.entity.ChatMessage;
import com.cinebook.repository.ChatMessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ChatWebSocketHandler — Xử lý WebSocket chat realtime
 * 
 * Cấu trúc: Mỗi user có 1 phòng chat riêng (roomId = "chat_{userId}")
 * Staff có thể vào nhiều phòng cùng lúc.
 */
@Component
@Slf4j
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ChatMessageRepository chatMessageRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Map: roomId -> Set<WebSocketSession>
    private final ConcurrentHashMap<String, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();

    public ChatWebSocketHandler(ChatMessageRepository chatMessageRepository) {
        this.chatMessageRepository = chatMessageRepository;
    }

    /**
     * Khi client kết nối WebSocket, thêm session vào phòng chat tương ứng.
     * RoomId được truyền qua query parameter: ws://host/ws/chat?roomId=chat_1
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String roomId = getRoomId(session);
        if (roomId != null) {
            rooms.computeIfAbsent(roomId, k -> ConcurrentHashMap.newKeySet()).add(session);
            log.info("💬 Chat connected: room={}, session={}", roomId, session.getId());
        }
    }

    /**
     * Xử lý tin nhắn đến từ client.
     * - Parse JSON payload (roomId, senderName, senderRole, content)
     * - Lưu tin nhắn vào DB
     * - Broadcast tới tất cả session đang trong cùng phòng chat
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        Map<String, String> data = objectMapper.readValue(payload, Map.class);

        String type = data.getOrDefault("type", "message");
        String roomId = data.get("roomId");
        String senderName = data.get("senderName");
        String senderRole = data.get("senderRole");

        if (roomId == null) return;

        // Typing indicator — broadcast mà không lưu DB
        if ("typing".equals(type)) {
            String response = objectMapper.writeValueAsString(Map.of(
                    "type", "typing",
                    "roomId", roomId,
                    "senderName", senderName != null ? senderName : "",
                    "senderRole", senderRole != null ? senderRole : ""
            ));
            broadcastToRoom(roomId, response, session); // Gửi cho người khác, không gửi cho chính mình
            return;
        }

        String content = data.get("content");
        if (content == null || content.trim().isEmpty()) return;

        // Lưu vào DB
        ChatMessage chatMsg = ChatMessage.builder()
                .roomId(roomId)
                .senderName(senderName)
                .senderRole(senderRole)
                .content(content.trim())
                .build();
        chatMessageRepository.save(chatMsg);

        // Broadcast đến tất cả session trong phòng
        String response = objectMapper.writeValueAsString(Map.of(
                "type", "message",
                "roomId", roomId,
                "senderName", senderName,
                "senderRole", senderRole,
                "content", content.trim(),
                "sentAt", LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        ));

        Set<WebSocketSession> roomSessions = rooms.get(roomId);
        if (roomSessions != null) {
            for (WebSocketSession s : roomSessions) {
                if (s.isOpen()) {
                    s.sendMessage(new TextMessage(response));
                }
            }
        }
    }

    /** Broadcast tin nhắn cho tất cả trong phòng, trừ sender */
    private void broadcastToRoom(String roomId, String message, WebSocketSession excludeSession) {
        Set<WebSocketSession> roomSessions = rooms.get(roomId);
        if (roomSessions != null) {
            for (WebSocketSession s : roomSessions) {
                if (s.isOpen() && !s.getId().equals(excludeSession.getId())) {
                    try {
                        s.sendMessage(new TextMessage(message));
                    } catch (Exception e) {
                        log.warn("⚠️ Lỗi gửi typing indicator: {}", e.getMessage());
                    }
                }
            }
        }
    }

    /**
     * Khi client ngắt kết nối, xóa session khỏi tất cả các phòng.
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        rooms.values().forEach(sessions -> sessions.remove(session));
        log.info("💬 Chat disconnected: {}", session.getId());
    }

    /**
     * Lấy roomId từ query parameter của WebSocket URI.
     * Ví dụ: URI = ws://localhost/ws/chat?roomId=chat_1 → return "chat_1"
     */
    private String getRoomId(WebSocketSession session) {
        String query = session.getUri() != null ? session.getUri().getQuery() : null;
        if (query != null) {
            for (String param : query.split("&")) {
                String[] kv = param.split("=");
                if (kv.length == 2 && "roomId".equals(kv[0])) {
                    return kv[1];
                }
            }
        }
        return null;
    }
}
