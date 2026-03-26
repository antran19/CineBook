package com.cinebook.controller;

import com.cinebook.model.entity.User;
import com.cinebook.model.enums.Role;
import com.cinebook.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * AuthController - Xử lý đăng nhập và đăng ký
 * 
 * @RequestMapping("/auth"): Tất cả URL trong controller này bắt đầu bằng /auth
 * VD: /auth/login, /auth/register
 */
@Controller
@RequestMapping("/auth")
@Slf4j
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Hiển thị trang đăng nhập
     * GET /auth/login
     */
    @GetMapping("/login")
    public String loginPage() {
        return "auth/login"; // templates/auth/login.html
    }

    /**
     * Hiển thị trang đăng ký
     * GET /auth/register
     */
    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("user", new User()); // Tạo object rỗng cho form
        return "auth/register"; // templates/auth/register.html
    }

    /**
     * Xử lý đăng ký tài khoản mới
     * POST /auth/register
     * 
     * @param user - Dữ liệu từ form đăng ký (Spring tự map từ form fields)
     * @param result - Kết quả validate (kiểm tra dữ liệu hợp lệ)
     * @param redirectAttributes - Dùng để truyền thông báo khi redirect
     */
    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("user") User user,
            BindingResult result,
            RedirectAttributes redirectAttributes
    ) {
        // Kiểm tra username đã tồn tại chưa
        if (userRepository.existsByUsername(user.getUsername())) {
            result.rejectValue("username", "error.user", "Tên đăng nhập đã tồn tại!");
        }

        // Kiểm tra email đã tồn tại chưa
        if (userRepository.existsByEmail(user.getEmail())) {
            result.rejectValue("email", "error.user", "Email đã được sử dụng!");
        }

        // Nếu có lỗi validate → quay lại trang đăng ký
        if (result.hasErrors()) {
            return "auth/register";
        }

        // Mã hóa mật khẩu trước khi lưu vào database
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole(Role.USER); // Mặc định là USER (không cho tự set ADMIN)
        user.setIsActive(true);

        // Lưu vào database
        userRepository.save(user);

        log.info("✅ Tài khoản mới đã đăng ký: {}", user.getUsername());

        // Redirect đến trang login + thông báo thành công
        redirectAttributes.addFlashAttribute("successMessage",
                "Đăng ký thành công! Vui lòng đăng nhập.");
        return "redirect:/auth/login";
    }
}
