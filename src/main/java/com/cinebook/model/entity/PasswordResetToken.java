package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entity Token đặt lại mật khẩu
 * 
 * Khi user yêu cầu quên mật khẩu:
 * 1. Hệ thống tạo token ngẫu nhiên (UUID)
 * 2. Lưu token vào bảng này (kèm user + thời hạn)
 * 3. User dùng token để đặt mật khẩu mới
 * 4. Token hết hạn sau 30 phút
 */
@Entity
@Table(name = "password_reset_tokens")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Token ngẫu nhiên (UUID)
    @Column(nullable = false, unique = true, length = 100)
    private String token;

    // User sở hữu token này
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Thời điểm hết hạn (30 phút sau khi tạo)
    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    // Đã sử dụng chưa
    @Column(name = "is_used")
    @Builder.Default
    private Boolean isUsed = false;

    /** Kiểm tra token đã hết hạn chưa */
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiryDate);
    }
}
