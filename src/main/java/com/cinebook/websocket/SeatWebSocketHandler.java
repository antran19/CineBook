package com.cinebook.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SeatWebSocketHandler - Xử lý chọn ghế realtime qua WebSocket
 * 
 * Khi user A chọn ghế → broadcast đến tất cả user khác cùng showtime
 * → ghế đó bị lock (xám) trên màn hình của họ.
 * 
 * Protocol:
 * Client → Server:
 *   {"action": "JOIN", "showtimeId": 1}
 *   {"action": "SELECT", "showtimeId": 1, "seatId": 5}
 *   {"action": "DESELECT", "showtimeId": 1, "seatId": 5}
 * 
 * Server → Client (broadcast):
 *   {"action": "SEAT_LOCKED", "seatId": 5, "userId": "abc"}
 *   {"action": "SEAT_UNLOCKED", "seatId": 5}
 *   {"action": "LOCKED_SEATS", "seatIds": [1,2,3]}
 */
@Component
@Slf4j
public class SeatWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // showtimeId → Set<WebSocketSession> (các user cùng xem 1 suất chiếu)
    private final Map<Long, Set<WebSocketSession>> showtimeRooms = new ConcurrentHashMap<>();

    // showtimeId → Set<seatId> (ghế đang bị lock bởi user khác)
    private final Map<Long, Map<String, Set<Long>>> userLockedSeats = new ConcurrentHashMap<>();

    // session → showtimeId (biết session thuộc room nào)
    private final Map<String, Long> sessionShowtime = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("🔌 WebSocket connected: {}", session.getId());
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            Map<String, Object> data = objectMapper.readValue(message.getPayload(), Map.class);
            String action = (String) data.get("action");
            Long showtimeId = Long.valueOf(data.get("showtimeId").toString());

            switch (action) {
                case "JOIN":
                    handleJoin(session, showtimeId);
                    break;
                case "SELECT":
                    Long selectSeatId = Long.valueOf(data.get("seatId").toString());
                    handleSelect(session, showtimeId, selectSeatId);
                    break;
                case "DESELECT":
                    Long deselectSeatId = Long.valueOf(data.get("seatId").toString());
                    handleDeselect(session, showtimeId, deselectSeatId);
                    break;
                default:
                    log.warn("Unknown action: {}", action);
            }
        } catch (Exception e) {
            log.error("❌ WebSocket error: {}", e.getMessage());
        }
    }

    /** User tham gia room (bắt đầu xem sơ đồ ghế) */
    private void handleJoin(WebSocketSession session, Long showtimeId) throws Exception {
        showtimeRooms.computeIfAbsent(showtimeId, k -> ConcurrentHashMap.newKeySet()).add(session);
        sessionShowtime.put(session.getId(), showtimeId);

        // Gửi danh sách ghế đang bị lock
        Set<Long> lockedSeats = getAllLockedSeats(showtimeId, session.getId());
        Map<String, Object> response = new HashMap<>();
        response.put("action", "LOCKED_SEATS");
        response.put("seatIds", lockedSeats);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));

        log.info("👤 Join room showtime #{}: session {}", showtimeId, session.getId());
    }

    /** User chọn ghế → lock cho người khác */
    private void handleSelect(WebSocketSession session, Long showtimeId, Long seatId) throws Exception {
        userLockedSeats
                .computeIfAbsent(showtimeId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(session.getId(), k -> ConcurrentHashMap.newKeySet())
                .add(seatId);

        // Broadcast SEAT_LOCKED đến các user khác
        Map<String, Object> response = new HashMap<>();
        response.put("action", "SEAT_LOCKED");
        response.put("seatId", seatId);
        response.put("userId", session.getId());
        broadcastToOthers(showtimeId, session, response);

        log.debug("🔒 Seat #{} locked by {}", seatId, session.getId());
    }

    /** User bỏ chọn ghế → unlock */
    private void handleDeselect(WebSocketSession session, Long showtimeId, Long seatId) throws Exception {
        Map<String, Set<Long>> roomLocks = userLockedSeats.get(showtimeId);
        if (roomLocks != null) {
            Set<Long> seats = roomLocks.get(session.getId());
            if (seats != null) seats.remove(seatId);
        }

        // Broadcast SEAT_UNLOCKED
        Map<String, Object> response = new HashMap<>();
        response.put("action", "SEAT_UNLOCKED");
        response.put("seatId", seatId);
        broadcastToOthers(showtimeId, session, response);

        log.debug("🔓 Seat #{} unlocked by {}", seatId, session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String sessionId = session.getId();
        Long showtimeId = sessionShowtime.remove(sessionId);

        if (showtimeId != null) {
            // Xóa session khỏi room
            Set<WebSocketSession> room = showtimeRooms.get(showtimeId);
            if (room != null) room.remove(session);

            // Unlock tất cả ghế của user này
            Map<String, Set<Long>> roomLocks = userLockedSeats.get(showtimeId);
            if (roomLocks != null) {
                Set<Long> lockedSeats = roomLocks.remove(sessionId);
                if (lockedSeats != null && !lockedSeats.isEmpty()) {
                    // Broadcast unlock tất cả ghế
                    for (Long seatId : lockedSeats) {
                        Map<String, Object> response = new HashMap<>();
                        response.put("action", "SEAT_UNLOCKED");
                        response.put("seatId", seatId);
                        broadcastToAll(showtimeId, response);
                    }
                    log.info("🔓 User disconnected, unlocked {} seats for showtime #{}", lockedSeats.size(), showtimeId);
                }
            }
        }
        log.info("🔌 WebSocket disconnected: {}", sessionId);
    }

    /** Broadcast message đến tất cả user khác cùng room */
    private void broadcastToOthers(Long showtimeId, WebSocketSession sender, Map<String, Object> data) {
        Set<WebSocketSession> room = showtimeRooms.get(showtimeId);
        if (room == null) return;

        String json;
        try {
            json = objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return;
        }

        for (WebSocketSession session : room) {
            if (session.isOpen() && !session.getId().equals(sender.getId())) {
                try {
                    session.sendMessage(new TextMessage(json));
                } catch (Exception e) {
                    log.warn("Broadcast error: {}", e.getMessage());
                }
            }
        }
    }

    /** Broadcast message đến tất cả user trong room */
    private void broadcastToAll(Long showtimeId, Map<String, Object> data) {
        Set<WebSocketSession> room = showtimeRooms.get(showtimeId);
        if (room == null) return;

        String json;
        try {
            json = objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return;
        }

        for (WebSocketSession session : room) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(json));
                } catch (Exception e) {
                    log.warn("Broadcast error: {}", e.getMessage());
                }
            }
        }
    }

    /** Lấy tất cả ghế đang bị lock bởi user khác */
    private Set<Long> getAllLockedSeats(Long showtimeId, String excludeSessionId) {
        Set<Long> locked = new HashSet<>();
        Map<String, Set<Long>> roomLocks = userLockedSeats.get(showtimeId);
        if (roomLocks != null) {
            for (Map.Entry<String, Set<Long>> entry : roomLocks.entrySet()) {
                if (!entry.getKey().equals(excludeSessionId)) {
                    locked.addAll(entry.getValue());
                }
            }
        }
        return locked;
    }
}
