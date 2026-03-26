package com.cinebook.service;

import com.cinebook.model.entity.User;
import com.cinebook.model.enums.Role;
import com.cinebook.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

/**
 * CustomOAuth2UserService — Xử lý đăng nhập qua Google OAuth2.
 * 
 * Luồng xử lý:
 * 1. Nhận thông tin từ Google (email, name, picture)
 * 2. Tìm user trong DB theo email
 * 3. Nếu chưa có → tạo tài khoản mới với role USER
 * 4. Trả về OAuth2User với quyền tương ứng
 * 
 * Lưu ý: BCryptPasswordEncoder được khởi tạo trực tiếp (không inject)
 * để tránh circular dependency với SecurityConfig.
 */
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;

@Service
@Slf4j
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;

    public CustomOAuth2UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Lớp ảo (Wrapper) lai ghép giữa OAuth2User và UserDetails:
     * 
     * [VẤN ĐỀ TRƯỚC ĐÂY]: 
     * - Khi login bằng Google, Spring Security mặc định sinh ra đối tượng DefaultOAuth2User.
     * - Nhưng ở BookingController, ProfileController... ta lại dùng @AuthenticationPrincipal UserDetails.
     * - Do DefaultOAuth2User không phải là UserDetails -> Spring ngầm ép kiểu thất bại -> Gán userDetails = null!
     * - Dẫn đến lỗi NullPointerException ở dòng `userDetails.getUsername()`.
     * 
     * [GIẢI PHÁP]:
     * - Tạo CustomOAuth2User KHẾ THỪA DefaultOAuth2User VÀ IMPLEMENTS UserDetails.
     * - Nhờ vậy, đối tượng trả về được Spring chấp nhận dưới cả 2 "thân phận" (Google User và System User).
     * - Khi getUsername(), ta rẽ nhánh để nó trả về `username` lấy từ Database (dbUsername).
     */
    public static class CustomOAuth2User extends DefaultOAuth2User implements UserDetails {
        private final String dbUsername;

        public CustomOAuth2User(User user, Map<String, Object> attributes, Collection<? extends GrantedAuthority> authorities) {
            super(authorities, attributes, "email");
            // Lưu giữ lại chính xác username được sinh ra trong DB (ví dụ: nguyenvana_1b4f)
            this.dbUsername = user.getUsername();
        }

        // --- Các hàm bắt buộc của interface UserDetails ---
        
        @Override 
        public String getPassword() { 
            return ""; // Mật khẩu trống vì đăng nhập Google không dùng pass
        }
        
        @Override 
        public String getUsername() { 
            return dbUsername; // Trả về username trong DB, để findByUsername luôn trúng!
        }
        
        @Override public boolean isAccountNonExpired() { return true; }
        @Override public boolean isAccountNonLocked() { return true; }
        @Override public boolean isCredentialsNonExpired() { return true; }
        @Override public boolean isEnabled() { return true; }
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);

        Map<String, Object> attributes = oAuth2User.getAttributes();
        String email = (String) attributes.get("email");
        String name = (String) attributes.get("name");
        String picture = (String) attributes.get("picture");

        log.info("🔐 Google Login: {} ({})", name, email);

        // Tìm hoặc tạo user
        User user = userRepository.findByEmail(email).orElseGet(() -> {
            String username = email.split("@")[0];
            if (userRepository.existsByUsername(username)) {
                username = username + "_" + UUID.randomUUID().toString().substring(0, 4);
            }

            // Dùng BCryptPasswordEncoder trực tiếp để tránh circular dependency
            User newUser = User.builder()
                    .username(username)
                    .password(new BCryptPasswordEncoder().encode(UUID.randomUUID().toString()))
                    .fullName(name != null ? name : username)
                    .email(email)
                    .avatar(picture)
                    .role(Role.USER)
                    .isActive(true)
                    .build();

            userRepository.save(newUser);
            log.info("✅ Tạo tài khoản Google mới: {} ({})", username, email);
            return newUser;
        });

        if (user.getAvatar() == null && picture != null) {
            user.setAvatar(picture);
            userRepository.save(user);
        }

        Collection<? extends GrantedAuthority> authorities = Collections.singleton(new SimpleGrantedAuthority(user.getRole().name()));
        return new CustomOAuth2User(user, attributes, authorities);
    }
}
