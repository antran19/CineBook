package com.cinebook.service;

import com.cinebook.model.entity.Booking;
import com.cinebook.model.entity.User;
import com.cinebook.model.enums.BookingStatus;
import com.cinebook.model.enums.PaymentStatus;
import com.cinebook.repository.BookingRepository;
import com.cinebook.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

/**
 * SePay Service - Tự động nhận diện chuyển khoản ngân hàng
 * 
 * Luồng hoạt động:
 * 1. Khách quét QR → Chuyển khoản vào tài khoản MB Bank (0974114657)
 * 2. SePay phát hiện giao dịch mới qua SMS biến động số dư
 * 3. Server CineBook gọi API SePay mỗi 10 giây để kiểm tra giao dịch mới
 * 4. So khớp nội dung chuyển khoản (chứa mã đơn "CB...") + số tiền
 * 5. Nếu khớp → Tự động xác nhận đơn hàng → Xuất vé cho khách
 * 
 * API SePay: https://my.sepay.vn/userapi/transactions/list
 * Docs: https://docs.sepay.vn/
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class SepayService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    // === CẤU HÌNH SEPAY ===
    // API Token lấy từ: SePay Dashboard → Cấu hình Công ty → API Access → Thêm API
    private static final String SEPAY_API_TOKEN = "6A2YWNOKGGLQ81PTV3RO9BQROKDREAZFH7P7FLDFBJGW6J5NHJUEA4YI8Y0HB9QF";
    
    // URL API lấy danh sách giao dịch
    private static final String SEPAY_API_URL = "https://my.sepay.vn/userapi/transactions/list";
    
    // Số tài khoản MB Bank nhận tiền
    private static final String BANK_ACCOUNT = "0974114657";

    // HTTP Client tái sử dụng (thread-safe)
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * SCHEDULED TASK: Tự động kiểm tra giao dịch mới từ SePay mỗi 10 giây
     * 
     * Chỉ chạy khi có đơn hàng đang ở trạng thái PENDING_VERIFICATION
     * (tức là khách đã bấm "Tôi đã chuyển khoản")
     */
    @Scheduled(fixedDelay = 30000, initialDelay = 30000) // 30 giây, chờ 30 giây
    public void checkPendingTransfers() {
        // Lấy tất cả đơn hàng đang chờ xác nhận chuyển khoản
        List<Booking> pendingBookings = bookingRepository.findByStatus(BookingStatus.PENDING_VERIFICATION);
        
        if (pendingBookings.isEmpty()) {
            return; // Không có đơn nào chờ → bỏ qua, không gọi API
        }

        log.debug("🔍 Kiểm tra {} đơn chờ xác nhận chuyển khoản...", pendingBookings.size());

        try {
            // Gọi API SePay lấy danh sách giao dịch gần đây
            JsonNode transactions = fetchRecentTransactions();
            
            if (transactions == null || !transactions.isArray()) {
                log.warn("⚠️ Không lấy được danh sách giao dịch từ SePay");
                return;
            }

            // Duyệt từng đơn hàng chờ xác nhận
            for (Booking booking : pendingBookings) {
                checkAndConfirmBooking(booking, transactions);
            }

        } catch (Exception e) {
            log.error("❌ Lỗi khi kiểm tra giao dịch SePay: {}", e.getMessage());
        }
    }

    /**
     * Gọi API SePay lấy danh sách giao dịch gần đây
     * 
     * API: GET https://my.sepay.vn/userapi/transactions/list
     * Header: Authorization: Bearer {API_TOKEN}
     * 
     * Response chứa mảng "transactions" với các field:
     * - transaction_content: Nội dung chuyển khoản
     * - amount_in: Số tiền nhận vào
     * - transaction_date: Ngày giao dịch
     */
    private JsonNode fetchRecentTransactions() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SEPAY_API_URL + "?limit=20")) // Lấy 20 giao dịch gần nhất
                .header("Authorization", "Bearer " + SEPAY_API_TOKEN)
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 200) {
            JsonNode root = objectMapper.readTree(response.body());
            return root.path("transactions");
        } else {
            log.warn("⚠️ SePay API trả về status: {}", response.statusCode());
            return null;
        }
    }

    /**
     * Kiểm tra xem booking có khớp với giao dịch nào không
     * 
     * Điều kiện khớp:
     * 1. Nội dung chuyển khoản CHỨA mã booking (VD: "CineBook CB20260326001234")
     * 2. Số tiền chuyển >= số tiền đơn hàng
     * 
     * Nếu khớp → Tự động xác nhận đơn hàng + xuất vé
     */
    private void checkAndConfirmBooking(Booking booking, JsonNode transactions) {
        String bookingCode = booking.getBookingCode();
        long expectedAmount = booking.getFinalAmount().longValue();

        for (JsonNode tx : transactions) {
            // Lấy nội dung chuyển khoản (viết hoa để so sánh không phân biệt hoa/thường)
            String content = tx.path("transaction_content").asText("").toUpperCase();
            // Lấy số tiền nhận vào
            long amountIn = tx.path("amount_in").asLong(0);

            // Kiểm tra: nội dung chứa mã booking VÀ số tiền >= số tiền đơn hàng
            if (content.contains(bookingCode.toUpperCase()) && amountIn >= expectedAmount) {
                log.info("✅ KHỚP GIAO DỊCH! Đơn: {} | Tiền: {}₫ | Nội dung: {}", 
                        bookingCode, amountIn, content);
                
                // Xác nhận đơn hàng
                confirmBookingPayment(booking);
                return; // Đã tìm thấy, không cần kiểm tra thêm
            }
        }
    }

    /**
     * Xác nhận thanh toán thành công cho đơn hàng
     * 
     * Các bước thực hiện:
     * 1. Cập nhật trạng thái: CONFIRMED + PAID
     * 2. Tích điểm Loyalty cho user
     * 3. Gửi email xác nhận kèm QR Code vé
     */
    private void confirmBookingPayment(Booking booking) {
        // Cập nhật trạng thái đơn hàng
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentStatus(PaymentStatus.PAID);
        bookingRepository.save(booking);

        // Tích điểm Loyalty
        User user = booking.getUser();
        user.addPoints(booking.getFinalAmount().longValue());
        userRepository.save(user);
        log.info("🎯 Tích điểm: {} +{}đ → {} điểm ({})",
                user.getUsername(), booking.getFinalAmount(),
                user.getLoyaltyPoints(), user.getMembershipTier());

        // Gửi email xác nhận vé
        try {
            emailService.sendBookingConfirmation(booking);
            log.info("📧 Đã gửi email xác nhận vé cho {}", user.getEmail());
        } catch (Exception e) {
            log.warn("⚠️ Không gửi được email: {}", e.getMessage());
        }

        log.info("🎬 ĐÃ TỰ ĐỘNG XÁC NHẬN ĐƠN {} - Khách: {} - Số tiền: {}₫",
                booking.getBookingCode(), user.getFullName(), booking.getFinalAmount());
    }

    /**
     * API cho Frontend polling: Kiểm tra trạng thái thanh toán của đơn hàng
     * 
     * Frontend gọi API này mỗi 3 giây để kiểm tra:
     * - Nếu trạng thái = CONFIRMED → Redirect sang trang thành công
     * - Nếu trạng thái = PENDING_VERIFICATION → Tiếp tục chờ
     */
    public boolean isPaymentConfirmed(String bookingCode) {
        return bookingRepository.findByBookingCode(bookingCode)
                .map(b -> b.getStatus() == BookingStatus.CONFIRMED)
                .orElse(false);
    }
}
