package com.cinebook.service;

import com.cinebook.model.entity.Booking;
import com.cinebook.model.entity.BookingSeat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

/**
 * EmailService — Gửi email xác nhận vé đặt phim
 */
@Service
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Gửi email xác nhận vé
     * Trích xuất dữ liệu TRƯỚC khi gửi async để tránh lỗi LazyInitialization
     */
    public void sendBookingConfirmation(Booking booking) {
        try {
            // Trích xuất dữ liệu trong session hiện tại (tránh lazy loading lỗi)
            String toEmail = booking.getUser().getEmail();
            String bookingCode = booking.getBookingCode();
            String movieTitle = booking.getShowtime().getMovie().getTitle();
            String cinemaName = booking.getShowtime().getScreen().getCinema().getName();
            String screenName = booking.getShowtime().getScreen().getName();
            String showTime = booking.getShowtime().getStartTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy"));
            String seats = booking.getBookingSeats().stream()
                    .map(bs -> bs.getSeat().getDisplayName())
                    .collect(Collectors.joining(", "));
            long finalAmount = booking.getFinalAmount().longValue();

            // Gửi async với dữ liệu đã trích xuất
            sendEmailAsync(toEmail, bookingCode, movieTitle, cinemaName, screenName, showTime, seats, finalAmount);

        } catch (Exception e) {
            log.warn("⚠️ Không thể chuẩn bị email: {}", e.getMessage());
        }
    }

    @Async
    public void sendEmailAsync(String toEmail, String bookingCode, String movieTitle,
                                String cinemaName, String screenName, String showTime,
                                String seats, long finalAmount) {
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");
            helper.setFrom("trannguyenminhan2005@gmail.com", "CineBook");
            helper.setTo(toEmail);
            helper.setSubject("🎬 CineBook — Xác nhận vé " + bookingCode);
            helper.setText(buildEmailHtml(movieTitle, bookingCode, cinemaName, screenName, showTime, seats, finalAmount), true);

            mailSender.send(msg);
            log.info("✅ Email xác nhận vé gửi thành công: {} → {}", bookingCode, toEmail);
        } catch (Exception e) {
            log.warn("⚠️ Không thể gửi email: {}", e.getMessage());
        }
    }

    private String buildEmailHtml(String movieTitle, String bookingCode, String cinemaName,
                                   String screenName, String showTime, String seats, long finalAmount) {
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#0a0a0a;font-family:'Segoe UI',Arial,sans-serif;">
            <div style="max-width:600px;margin:0 auto;background:#141414;border-radius:12px;overflow:hidden;margin-top:20px;margin-bottom:20px;">
                <div style="background:linear-gradient(135deg,#E50914,#FF6B35);padding:25px;text-align:center;">
                    <h1 style="color:white;margin:0;font-size:24px;">🎬 CineBook</h1>
                    <p style="color:rgba(255,255,255,0.8);margin:5px 0 0;">Xác nhận đặt vé thành công</p>
                </div>
                <div style="padding:30px;">
                    <div style="text-align:center;margin-bottom:25px;">
                        <div style="font-size:48px;">✅</div>
                        <h2 style="color:white;margin:10px 0;">Đặt Vé Thành Công!</h2>
                    </div>
                    <div style="background:#1a1a2e;border-radius:12px;padding:20px;border:1px solid rgba(255,255,255,0.08);">
                        <h3 style="color:#E50914;margin:0 0 15px;">%s</h3>
                        <table style="width:100%%;color:white;font-size:14px;">
                            <tr style="border-bottom:1px solid rgba(255,255,255,0.08);">
                                <td style="padding:10px 0;color:#8892B0;">Mã vé</td>
                                <td style="padding:10px 0;text-align:right;font-weight:bold;">%s</td>
                            </tr>
                            <tr style="border-bottom:1px solid rgba(255,255,255,0.08);">
                                <td style="padding:10px 0;color:#8892B0;">Rạp</td>
                                <td style="padding:10px 0;text-align:right;">%s</td>
                            </tr>
                            <tr style="border-bottom:1px solid rgba(255,255,255,0.08);">
                                <td style="padding:10px 0;color:#8892B0;">Phòng</td>
                                <td style="padding:10px 0;text-align:right;">%s</td>
                            </tr>
                            <tr style="border-bottom:1px solid rgba(255,255,255,0.08);">
                                <td style="padding:10px 0;color:#8892B0;">Suất chiếu</td>
                                <td style="padding:10px 0;text-align:right;">%s</td>
                            </tr>
                            <tr style="border-bottom:1px solid rgba(255,255,255,0.08);">
                                <td style="padding:10px 0;color:#8892B0;">Ghế</td>
                                <td style="padding:10px 0;text-align:right;color:#E50914;font-weight:bold;">%s</td>
                            </tr>
                            <tr>
                                <td style="padding:10px 0;color:#8892B0;">Tổng tiền</td>
                                <td style="padding:10px 0;text-align:right;color:#E50914;font-size:18px;font-weight:bold;">%s₫</td>
                            </tr>
                        </table>
                    </div>
                    <div style="margin-top:20px;padding:15px;background:rgba(255,215,0,0.08);border-radius:8px;border-left:3px solid #FFD700;">
                        <p style="color:#FFD700;margin:0;font-size:13px;">⏰ Vui lòng đến rạp trước giờ chiếu 15 phút và xuất trình mã vé để nhận vé.</p>
                    </div>
                    <div style="text-align:center;margin-top:25px;">
                        <a href="http://localhost:8080/bookings/history"
                           style="display:inline-block;background:linear-gradient(135deg,#E50914,#FF6B35);color:white;padding:12px 30px;border-radius:8px;text-decoration:none;font-weight:600;">
                            Xem vé của tôi
                        </a>
                    </div>
                </div>
                <div style="background:#0a0a0a;padding:20px;text-align:center;color:#8892B0;font-size:12px;">
                    <p>CineBook — Hệ thống đặt vé xem phim trực tuyến</p>
                    <p>Hotline: 1900 6017 | Email: support@cinebook.vn</p>
                </div>
            </div>
            </body>
            </html>
            """.formatted(
                movieTitle, bookingCode, cinemaName, screenName, showTime, seats,
                String.format("%,d", finalAmount)
        );
    }
}
