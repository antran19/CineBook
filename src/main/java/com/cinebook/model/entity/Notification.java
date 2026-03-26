package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Entity Thông báo - Gửi thông báo cho user
 * 
 * Các loại thông báo:
 * - BOOKING_SUCCESS: Đặt vé thành công
 * - BOOKING_CANCELLED: Vé bị hủy
 * - PROMOTION: Khuyến mãi
 * - SYSTEM: Thông báo hệ thống
 * - TIER_UP: Lên hạng thành viên
 */
@Entity
@Table(name = "notifications")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Người nhận thông báo
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Tiêu đề thông báo
    @Column(nullable = false, columnDefinition = "NVARCHAR(200)")
    private String title;

    // Nội dung thông báo
    @Column(columnDefinition = "NVARCHAR(500)")
    private String message;

    // Loại thông báo (BOOKING_SUCCESS, PROMOTION, SYSTEM, TIER_UP)
    @Column(length = 30)
    @Builder.Default
    private String type = "SYSTEM";

    // Link liên kết (VD: /profile, /bookings/history)
    @Column(length = 255)
    private String link;

    // Đã đọc chưa
    @Column(name = "is_read")
    @Builder.Default
    private Boolean isRead = false;

    // Thời gian tạo
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
