package com.cinebook.repository;

import com.cinebook.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository cho bảng Users - Truy vấn database
 * 
 * JpaRepository<User, Long> nghĩa là:
 * - User: Entity thao tác với bảng users
 * - Long: Kiểu dữ liệu của khóa chính (id)
 * 
 * Kế thừa JpaRepository sẽ TỰ ĐỘNG có sẵn các hàm:
 * - findAll()          → Lấy tất cả users
 * - findById(id)       → Tìm user theo id
 * - save(user)         → Thêm mới hoặc cập nhật user
 * - deleteById(id)     → Xóa user theo id
 * - count()            → Đếm số lượng users
 * 
 * Spring Data JPA sẽ TỰ ĐỘNG tạo SQL query dựa trên TÊN HÀM:
 * - findByUsername(username) → SELECT * FROM users WHERE username = ?
 * - findByEmail(email)      → SELECT * FROM users WHERE email = ?
 * - existsByUsername(name)   → SELECT COUNT(*) > 0 FROM users WHERE username = ?
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Tìm user theo username (dùng cho đăng nhập)
    Optional<User> findByUsername(String username);

    // Tìm user theo email
    Optional<User> findByEmail(String email);

    // Kiểm tra username đã tồn tại chưa (dùng cho đăng ký)
    boolean existsByUsername(String username);

    // Kiểm tra email đã tồn tại chưa
    boolean existsByEmail(String email);
}
