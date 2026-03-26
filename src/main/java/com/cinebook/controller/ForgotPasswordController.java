package com.cinebook.controller;

import com.cinebook.model.entity.PasswordResetToken;
import com.cinebook.model.entity.User;
import com.cinebook.repository.PasswordResetTokenRepository;
import com.cinebook.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * ForgotPasswordController - Xử lý quên mật khẩu
 * 
 * Luồng hoạt động:
 * 1. User nhập email → GET /auth/forgot-password
 * 2. Hệ thống tạo token → hiển thị link reset (demo, không gửi email)
 * 3. User click link → GET /auth/reset-password?token=xxx
 * 4. User nhập mật khẩu mới → POST /auth/reset-password
 * 5. Đổi mật khẩu thành công → redirect login
 */
@Controller
@RequestMapping("/auth")
@Slf4j
public class ForgotPasswordController {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    public ForgotPasswordController(UserRepository userRepository,
                                     PasswordResetTokenRepository tokenRepository,
                                     PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Hiển thị form quên mật khẩu */
    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "auth/forgot-password";
    }

    /** Xử lý yêu cầu quên mật khẩu */
    @PostMapping("/forgot-password")
    @Transactional
    public String processForgotPassword(@RequestParam String email,
                                         Model model,
                                         RedirectAttributes redirectAttributes) {
        // Tìm user theo email
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            model.addAttribute("error", "Email không tồn tại trong hệ thống!");
            return "auth/forgot-password";
        }

        // Xóa token cũ nếu có
        tokenRepository.deleteByUserId(user.getId());

        // Tạo token mới (UUID) — hết hạn sau 30 phút
        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .user(user)
                .expiryDate(LocalDateTime.now().plusMinutes(30))
                .build();
        tokenRepository.save(resetToken);

        log.info("🔑 Tạo token reset mật khẩu cho: {} (token: {})", email, token);

        // Hiển thị link reset (demo mode — không gửi email thật)
        String resetLink = "/auth/reset-password?token=" + token;
        model.addAttribute("resetLink", resetLink);
        model.addAttribute("email", email);
        model.addAttribute("success", true);

        return "auth/forgot-password";
    }

    /** Hiển thị form đặt lại mật khẩu */
    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam String token, Model model) {
        PasswordResetToken resetToken = tokenRepository.findByToken(token).orElse(null);

        if (resetToken == null) {
            model.addAttribute("error", "Token không hợp lệ!");
            return "auth/forgot-password";
        }
        if (resetToken.isExpired()) {
            model.addAttribute("error", "Token đã hết hạn! Vui lòng yêu cầu lại.");
            return "auth/forgot-password";
        }
        if (resetToken.getIsUsed()) {
            model.addAttribute("error", "Token đã được sử dụng!");
            return "auth/forgot-password";
        }

        model.addAttribute("token", token);
        return "auth/reset-password";
    }

    /** Xử lý đặt lại mật khẩu */
    @PostMapping("/reset-password")
    @Transactional
    public String processResetPassword(@RequestParam String token,
                                        @RequestParam String password,
                                        @RequestParam String confirmPassword,
                                        Model model,
                                        RedirectAttributes redirectAttributes) {
        // Validate token
        PasswordResetToken resetToken = tokenRepository.findByToken(token).orElse(null);
        if (resetToken == null || resetToken.isExpired() || resetToken.getIsUsed()) {
            model.addAttribute("error", "Token không hợp lệ hoặc đã hết hạn!");
            return "auth/forgot-password";
        }

        // Validate mật khẩu
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Mật khẩu xác nhận không khớp!");
            model.addAttribute("token", token);
            return "auth/reset-password";
        }
        if (password.length() < 6) {
            model.addAttribute("error", "Mật khẩu phải từ 6 ký tự trở lên!");
            model.addAttribute("token", token);
            return "auth/reset-password";
        }

        // Đổi mật khẩu
        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(password));
        userRepository.save(user);

        // Đánh dấu token đã sử dụng
        resetToken.setIsUsed(true);
        tokenRepository.save(resetToken);

        log.info("✅ Đổi mật khẩu thành công cho: {}", user.getUsername());

        redirectAttributes.addFlashAttribute("successMessage",
                "Đổi mật khẩu thành công! Vui lòng đăng nhập.");
        return "redirect:/auth/login";
    }
}
