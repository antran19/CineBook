package com.cinebook.service.impl;

import com.cinebook.model.entity.User;
import com.cinebook.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Custom UserDetailsService - Nơi Spring Security lấy thông tin user để xác thực
 * 
 * Khi user đăng nhập, Spring Security gọi hàm loadUserByUsername()
 * để tìm user trong database và kiểm tra mật khẩu.
 * 
 * Luồng hoạt động:
 * 1. User nhập username + password trên form login
 * 2. Spring Security gọi loadUserByUsername(username)
 * 3. Hàm này tìm user trong database
 * 4. Trả về UserDetails (chứa username, password đã mã hóa, quyền)
 * 5. Spring Security so sánh password nhập vào với password đã mã hóa
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Tìm user theo username trong database
     * 
     * @param username - Username người dùng nhập vào form login
     * @return UserDetails - Object chứa thông tin xác thực
     * @throws UsernameNotFoundException - Nếu không tìm thấy user
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Tìm user trong database (có thể tìm bằng username hoặc email)
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Không tìm thấy tài khoản: " + username));

        // Kiểm tra tài khoản có bị khóa không
        if (!user.getIsActive()) {
            throw new UsernameNotFoundException("Tài khoản đã bị khóa: " + username);
        }

        // Trả về UserDetails cho Spring Security
        // SimpleGrantedAuthority chuyển role thành quyền hạn
        // VD: Role.ADMIN => authority "ADMIN"
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                Collections.singletonList(
                        new SimpleGrantedAuthority(user.getRole().name())
                )
        );
    }
}
