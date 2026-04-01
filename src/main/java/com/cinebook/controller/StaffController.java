package com.cinebook.controller;

import com.cinebook.model.entity.Booking;
import com.cinebook.model.enums.BookingStatus;
import com.cinebook.repository.BookingRepository;
import com.cinebook.service.QRCodeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * StaffController — Nhân viên quét QR check-in vé
 */
@Controller
@RequestMapping("/staff")
@Slf4j
public class StaffController {

    private final BookingRepository bookingRepository;
    private final QRCodeService qrCodeService;

    public StaffController(BookingRepository bookingRepository, QRCodeService qrCodeService) {
        this.bookingRepository = bookingRepository;
        this.qrCodeService = qrCodeService;
    }

    /**
     * Dashboard dành cho nhân viên
     */
    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        long totalBookings = bookingRepository.count();
        model.addAttribute("totalBookings", totalBookings);
        return "staff/dashboard";
    }

    /**
     * Trang soát vé thống nhất (QR + nhập mã thủ công)
     */
    @GetMapping("/check-in")
    public String checkInPage() {
        return "staff/check-in";
    }

    /**
     * Redirect cũ → trang soát vé mới
     */
    @GetMapping("/check-ticket")
    public String checkTicketRedirect() {
        return "redirect:/staff/check-in";
    }

    /**
     * Đánh dấu vé đã sử dụng
     */
    @PostMapping("/mark-used/{code}")
    public String markTicketUsed(@PathVariable String code, RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findByBookingCode(code).orElse(null);
        if (booking != null && booking.getStatus() == BookingStatus.CONFIRMED) {
            booking.setStatus(BookingStatus.USED);
            bookingRepository.save(booking);
            log.info("Ticket {} marked as used by staff.", code);
        }
        
        return "redirect:/staff/check-in";
    }

    /**
     * API xử lý check-in khi quét QR hoặc nhập mã vé
     */
    @PostMapping("/api/check-in")
    @ResponseBody
    public ResponseEntity<?> processCheckIn(@RequestBody Map<String, String> request) {
        String input = request.get("code");
        if (input == null || input.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Mã vé không hợp lệ"));
        }

        // Parse QR hoặc dùng mã trực tiếp
        String bookingCode = qrCodeService.parseQRCode(input);
        if (bookingCode == null) bookingCode = input.trim();

        Booking booking = bookingRepository.findByBookingCode(bookingCode).orElse(null);
        if (booking == null) {
            return ResponseEntity.ok(Map.of("success", false, "message", "❌ Không tìm thấy mã vé: " + bookingCode));
        }

        // Kiểm tra trạng thái
        if (booking.getStatus() == BookingStatus.USED) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "⚠️ Vé đã được sử dụng trước đó!"
            ));
        }

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "❌ Vé chưa được thanh toán! Trạng thái: " + booking.getStatus()
            ));
        }

        // ✅ Check-in thành công
        booking.setStatus(BookingStatus.USED);
        bookingRepository.save(booking);

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
        String movieTitle = booking.getShowtime().getMovie().getTitle();
        String showTime = booking.getShowtime().getStartTime().format(dtf);
        String seats = booking.getBookingSeats().stream()
                .map(bs -> bs.getSeat().getDisplayName())
                .collect(java.util.stream.Collectors.joining(", "));

        log.info("✅ Staff check-in: {} → {} ({})", bookingCode, movieTitle, seats);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "✅ Check-in thành công!",
                "movieTitle", movieTitle,
                "showTime", showTime,
                "seats", seats,
                "bookingCode", bookingCode,
                "cinema", booking.getShowtime().getScreen().getCinema().getName(),
                "screen", booking.getShowtime().getScreen().getName()
        ));
    }
}
