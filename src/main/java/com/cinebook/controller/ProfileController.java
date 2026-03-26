package com.cinebook.controller;

import com.cinebook.model.entity.Booking;
import com.cinebook.model.entity.User;
import com.cinebook.model.enums.MembershipTier;
import com.cinebook.repository.BookingRepository;
import com.cinebook.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * ProfileController - Trang cá nhân & thẻ thành viên
 * 
 * Chức năng:
 * - Xem thông tin cá nhân
 * - Chỉnh sửa thông tin cá nhân (họ tên, email, phone, ngày sinh)
 * - Đổi mật khẩu
 * - Xem thẻ thành viên (hạng + điểm + tiến trình lên hạng)
 */
@Controller
@RequestMapping("/profile")
@Slf4j
public class ProfileController {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileController(UserRepository userRepository,
                             BookingRepository bookingRepository,
                             PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Trang profile chính — thông tin cá nhân + thẻ thành viên */
    @GetMapping({"", "/"})
    public String profile(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Lấy lịch sử booking
        List<Booking> bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId());

        // Tính tổng chi tiêu
        BigDecimal totalSpent = bookings.stream()
                .filter(b -> b.getPaymentStatus().name().equals("PAID"))
                .map(Booking::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Tiến trình lên hạng tiếp theo
        int pointsToNext = user.pointsToNextTier();
        MembershipTier nextTier = getNextTier(user.getMembershipTier());

        // Phần trăm tiến trình
        int progressPercent = 0;
        if (nextTier != null) {
            int currentTierMin = user.getMembershipTier().getRequiredPoints();
            int nextTierMin = nextTier.getRequiredPoints();
            int range = nextTierMin - currentTierMin;
            int progress = user.getTotalPoints() - currentTierMin;
            progressPercent = range > 0 ? Math.min(100, (progress * 100) / range) : 100;
        } else {
            progressPercent = 100; // DIAMOND max
        }

        model.addAttribute("user", user);
        model.addAttribute("bookings", bookings);
        model.addAttribute("totalSpent", totalSpent);
        model.addAttribute("pointsToNext", pointsToNext);
        model.addAttribute("nextTier", nextTier);
        model.addAttribute("progressPercent", progressPercent);
        model.addAttribute("totalBookings", bookings.size());

        return "profile/index";
    }

    /** Form chỉnh sửa thông tin cá nhân */
    @GetMapping("/edit")
    public String editProfileForm(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));
        model.addAttribute("user", user);
        return "profile/edit";
    }

    /** Lưu thông tin cá nhân đã chỉnh sửa */
    @PostMapping("/edit")
    public String saveProfile(@AuthenticationPrincipal UserDetails userDetails,
                              @RequestParam String fullName,
                              @RequestParam(required = false) String email,
                              @RequestParam(required = false) String phone,
                              @RequestParam(required = false) String dateOfBirth,
                              RedirectAttributes redirectAttributes) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Cập nhật thông tin
        user.setFullName(fullName);
        if (phone != null && !phone.isBlank()) user.setPhone(phone);
        if (dateOfBirth != null && !dateOfBirth.isBlank()) {
            user.setDateOfBirth(LocalDate.parse(dateOfBirth));
        }

        // Check email trùng (trừ email hiện tại của user)
        if (email != null && !email.isBlank() && !email.equals(user.getEmail())) {
            if (userRepository.existsByEmail(email)) {
                redirectAttributes.addFlashAttribute("error", "Email đã được sử dụng bởi tài khoản khác!");
                return "redirect:/profile/edit";
            }
            user.setEmail(email);
        }

        userRepository.save(user);
        log.info("✅ Cập nhật profile: {}", user.getUsername());
        redirectAttributes.addFlashAttribute("success", "Cập nhật thông tin thành công!");
        return "redirect:/profile";
    }

    /** Đổi mật khẩu */
    @PostMapping("/change-password")
    public String changePassword(@AuthenticationPrincipal UserDetails userDetails,
                                 @RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes redirectAttributes) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "Mật khẩu hiện tại không đúng!");
            return "redirect:/profile/edit";
        }

        // Kiểm tra mật khẩu mới
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "Mật khẩu mới không khớp!");
            return "redirect:/profile/edit";
        }
        if (newPassword.length() < 6) {
            redirectAttributes.addFlashAttribute("error", "Mật khẩu mới phải từ 6 ký tự!");
            return "redirect:/profile/edit";
        }

        // Đổi mật khẩu
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        log.info("✅ Đổi mật khẩu thành công: {}", user.getUsername());
        redirectAttributes.addFlashAttribute("success", "Đổi mật khẩu thành công!");
        return "redirect:/profile";
    }

    /** Lấy hạng tiếp theo */
    private MembershipTier getNextTier(MembershipTier current) {
        return switch (current) {
            case BRONZE -> MembershipTier.SILVER;
            case SILVER -> MembershipTier.GOLD;
            case GOLD -> MembershipTier.DIAMOND;
            case DIAMOND -> null;
        };
    }
}
