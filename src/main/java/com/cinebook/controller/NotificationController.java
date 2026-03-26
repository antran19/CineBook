package com.cinebook.controller;

import com.cinebook.model.entity.Notification;
import com.cinebook.model.entity.User;
import com.cinebook.repository.NotificationRepository;
import com.cinebook.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * NotificationController - API thông báo (AJAX / REST)
 * 
 * Các endpoint:
 * - GET  /api/notifications       → Lấy danh sách thông báo
 * - GET  /api/notifications/count  → Đếm thông báo chưa đọc
 * - POST /api/notifications/{id}/read → Đánh dấu đã đọc
 * - POST /api/notifications/read-all  → Đánh dấu tất cả đã đọc
 */
@RestController
@RequestMapping("/api/notifications")
@Slf4j
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationController(NotificationRepository notificationRepository,
                                   UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    /** Lấy danh sách 20 thông báo gần nhất */
    @GetMapping
    public ResponseEntity<?> getNotifications(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) return ResponseEntity.badRequest().build();

        List<Notification> notifications = notificationRepository
                .findTop20ByUserIdOrderByCreatedAtDesc(user.getId());

        // Chuyển sang Map để trả về JSON
        List<Map<String, Object>> result = new ArrayList<>();
        for (Notification n : notifications) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", n.getId());
            map.put("title", n.getTitle());
            map.put("message", n.getMessage());
            map.put("type", n.getType());
            map.put("link", n.getLink());
            map.put("isRead", n.getIsRead());
            map.put("createdAt", n.getCreatedAt().toString());
            result.add(map);
        }
        return ResponseEntity.ok(result);
    }

    /** Đếm số thông báo chưa đọc */
    @GetMapping("/count")
    public ResponseEntity<?> getUnreadCount(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) return ResponseEntity.ok(Map.of("count", 0));

        long count = notificationRepository.countByUserIdAndIsReadFalse(user.getId());
        return ResponseEntity.ok(Map.of("count", count));
    }

    /** Đánh dấu 1 thông báo đã đọc */
    @PostMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(@PathVariable Long id) {
        Notification notification = notificationRepository.findById(id).orElse(null);
        if (notification == null) return ResponseEntity.notFound().build();

        notification.setIsRead(true);
        notificationRepository.save(notification);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /** Đánh dấu tất cả đã đọc */
    @PostMapping("/read-all")
    public ResponseEntity<?> markAllAsRead(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) return ResponseEntity.badRequest().build();

        List<Notification> unread = notificationRepository
                .findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId());
        unread.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(unread);

        log.info("✅ Đánh dấu tất cả đã đọc cho user: {}", user.getUsername());
        return ResponseEntity.ok(Map.of("success", true, "count", unread.size()));
    }
}
