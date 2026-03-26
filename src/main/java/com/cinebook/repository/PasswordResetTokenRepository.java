package com.cinebook.repository;

import com.cinebook.model.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository cho bảng password_reset_tokens
 */
@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    
    // Tìm token theo giá trị token string
    Optional<PasswordResetToken> findByToken(String token);

    // Xóa tất cả token của 1 user (khi tạo token mới)
    void deleteByUserId(Long userId);
}
