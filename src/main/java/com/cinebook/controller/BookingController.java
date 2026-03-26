package com.cinebook.controller;

import com.cinebook.model.entity.*;
import com.cinebook.model.enums.BookingStatus;
import com.cinebook.model.enums.PaymentMethod;
import com.cinebook.model.enums.PaymentStatus;
import com.cinebook.repository.*;
import com.cinebook.service.VNPayService;
import com.cinebook.service.EmailService;
import com.cinebook.service.PricingService;
import com.cinebook.service.QRCodeService;
import com.cinebook.service.SepayService;
import org.springframework.http.ResponseEntity;
import java.util.HashMap;
import java.util.Optional;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * BookingController - Xử lý toàn bộ luồng đặt vé
 * 
 * Luồng đặt vé hoàn chỉnh:
 * 1. Chọn ghế      → /bookings/select-seat?showtimeId=1
 * 2. Chọn combo    → /bookings/select-combo
 * 3. Xác nhận      → /bookings/confirm
 * 4. Chọn thanh toán → /bookings/payment (MỚI - Phase 6)
 * 5. Xử lý thanh toán:
 *    - VNPay        → redirect đến VNPay → callback /bookings/vnpay-return
 *    - QR chuyển khoản → hiển thị QR + đợi xác nhận
 * 6. Đặt vé thành công → /bookings/success/{bookingCode}
 */
@Controller
@RequestMapping("/bookings")
@Slf4j
public class BookingController {

    private final ShowtimeRepository showtimeRepository;
    private final SeatRepository seatRepository;
    private final ComboRepository comboRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final VNPayService vnPayService;
    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final PricingService pricingService;
    private final QRCodeService qrCodeService;
    private final PromotionRepository promotionRepository;
    private final SepayService sepayService;

    // Constructor Injection
    public BookingController(ShowtimeRepository showtimeRepository,
                             SeatRepository seatRepository,
                             ComboRepository comboRepository,
                             BookingRepository bookingRepository,
                             UserRepository userRepository,
                             VNPayService vnPayService,
                             NotificationRepository notificationRepository,
                             EmailService emailService,
                             PricingService pricingService,
                             QRCodeService qrCodeService,
                             PromotionRepository promotionRepository,
                             SepayService sepayService) {
        this.showtimeRepository = showtimeRepository;
        this.seatRepository = seatRepository;
        this.comboRepository = comboRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.vnPayService = vnPayService;
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
        this.pricingService = pricingService;
        this.qrCodeService = qrCodeService;
        this.promotionRepository = promotionRepository;
        this.sepayService = sepayService;
    }

    // ========================
    // BƯỚC 1: CHỌN GHẾ
    // ========================
    @GetMapping("/select-seat")
    public String selectSeat(@RequestParam Long showtimeId, Model model) {
        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy suất chiếu"));

        List<Seat> allSeats = seatRepository
                .findByScreenIdAndIsActiveTrueOrderByRowNameAscSeatNumberAsc(showtime.getScreen().getId());

        List<Seat> bookedSeats = seatRepository.findBookedSeatsByShowtimeId(showtimeId);
        List<Long> bookedSeatIds = bookedSeats.stream().map(Seat::getId).collect(Collectors.toList());

        model.addAttribute("showtime", showtime);
        model.addAttribute("allSeats", allSeats);
        model.addAttribute("bookedSeatIds", bookedSeatIds);

        // Dynamic Pricing
        BigDecimal dynamicPrice = pricingService.calculateDynamicPrice(showtime.getBasePrice(), showtime.getStartTime());
        PricingService.PricingInfo pricingInfo = pricingService.getPricingInfo(showtime.getStartTime());
        model.addAttribute("dynamicPrice", dynamicPrice);
        model.addAttribute("pricingInfo", pricingInfo);
        return "booking/select-seat";
    }

    // ========================
    // BƯỚC 2: CHỌN COMBO
    // ========================
    @PostMapping("/select-combo")
    public String selectCombo(@RequestParam Long showtimeId,
                              @RequestParam List<Long> seatIds,
                              Model model) {
        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy suất chiếu"));

        List<Seat> selectedSeats = seatRepository.findAllById(seatIds);
        List<Combo> combos = comboRepository.findByIsActiveTrue();

        // Tính tổng tiền ghế (Dynamic Pricing)
        BigDecimal dynamicPrice = pricingService.calculateDynamicPrice(showtime.getBasePrice(), showtime.getStartTime());
        BigDecimal seatTotal = BigDecimal.ZERO;
        for (Seat seat : selectedSeats) {
            BigDecimal seatPrice = dynamicPrice
                    .multiply(BigDecimal.valueOf(seat.getType().getPriceMultiplier()));
            seatTotal = seatTotal.add(seatPrice);
        }

        PricingService.PricingInfo pricingInfo = pricingService.getPricingInfo(showtime.getStartTime());
        model.addAttribute("showtime", showtime);
        model.addAttribute("selectedSeats", selectedSeats);
        model.addAttribute("seatIds", seatIds);
        model.addAttribute("combos", combos);
        model.addAttribute("seatTotal", seatTotal);
        model.addAttribute("dynamicPrice", dynamicPrice);
        model.addAttribute("pricingInfo", pricingInfo);

        return "booking/select-combo";
    }

    // ========================
    // BƯỚC 3: XÁC NHẬN ĐƠN
    // ========================
    @PostMapping("/confirm")
    public String confirmBooking(@RequestParam Long showtimeId,
                                 @RequestParam List<Long> seatIds,
                                 @RequestParam(required = false) List<Long> comboIds,
                                 @RequestParam(required = false) List<Integer> comboQuantities,
                                 @RequestParam(required = false) Map<String, String> allParams,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 Model model) {
        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy suất chiếu"));
        List<Seat> selectedSeats = seatRepository.findAllById(seatIds);
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user"));

        // Tính tiền ghế (Dynamic Pricing)
        BigDecimal dynamicPrice = pricingService.calculateDynamicPrice(showtime.getBasePrice(), showtime.getStartTime());
        BigDecimal seatTotal = BigDecimal.ZERO;
        for (Seat seat : selectedSeats) {
            BigDecimal seatPrice = dynamicPrice
                    .multiply(BigDecimal.valueOf(seat.getType().getPriceMultiplier()));
            seatTotal = seatTotal.add(seatPrice);
        }

        // Tính tiền combo + phụ phí nâng cỡ nước
        BigDecimal comboTotal = BigDecimal.ZERO;
        BigDecimal drinkUpgrade = BigDecimal.ZERO;
        if (comboIds != null && comboQuantities != null) {
            for (int i = 0; i < comboIds.size(); i++) {
                int qty = comboQuantities.get(i);
                if (qty > 0) {
                    Combo combo = comboRepository.findById(comboIds.get(i)).orElse(null);
                    if (combo != null) {
                        comboTotal = comboTotal.add(combo.getPrice()
                                .multiply(BigDecimal.valueOf(qty)));
                    }
                    // Phụ phí nâng cỡ nước
                    String drinkSize = allParams != null ? allParams.get("drinkSizes[" + i + "]") : null;
                    if ("L".equals(drinkSize)) {
                        drinkUpgrade = drinkUpgrade.add(BigDecimal.valueOf(5000L * qty));
                    } else if ("XL".equals(drinkSize)) {
                        drinkUpgrade = drinkUpgrade.add(BigDecimal.valueOf(10000L * qty));
                    }
                }
            }
        }
        comboTotal = comboTotal.add(drinkUpgrade);

        BigDecimal totalAmount = seatTotal.add(comboTotal);

        // === GIẢM GIÁ THEO HẠNG THÀNH VIÊN ===
        int discountPercent = user.getMembershipTier().getDiscountPercent();
        BigDecimal discount = totalAmount.multiply(BigDecimal.valueOf(discountPercent))
                .divide(BigDecimal.valueOf(100));
        BigDecimal finalAmount = totalAmount.subtract(discount);

        // Lấy thông tin customize để truyền sang confirm page
        java.util.List<String> popcornFlavors = new java.util.ArrayList<>();
        java.util.List<String> drinkSizes = new java.util.ArrayList<>();
        if (comboIds != null) {
            for (int i = 0; i < comboIds.size(); i++) {
                String flavor = allParams != null ? allParams.get("popcornFlavors[" + i + "]") : "Bơ";
                String size = allParams != null ? allParams.get("drinkSizes[" + i + "]") : "M";
                popcornFlavors.add(flavor != null ? flavor : "Bơ");
                drinkSizes.add(size != null ? size : "M");
            }
        }

        PricingService.PricingInfo pricingInfo = pricingService.getPricingInfo(showtime.getStartTime());
        model.addAttribute("showtime", showtime);
        model.addAttribute("selectedSeats", selectedSeats);
        model.addAttribute("seatIds", seatIds);
        model.addAttribute("comboIds", comboIds);
        model.addAttribute("comboQuantities", comboQuantities);
        model.addAttribute("seatTotal", seatTotal);
        model.addAttribute("comboTotal", comboTotal);
        model.addAttribute("drinkUpgrade", drinkUpgrade);
        model.addAttribute("totalAmount", totalAmount);
        model.addAttribute("discountPercent", discountPercent);
        model.addAttribute("discount", discount);
        model.addAttribute("finalAmount", finalAmount);
        model.addAttribute("user", user);
        model.addAttribute("dynamicPrice", dynamicPrice);
        model.addAttribute("pricingInfo", pricingInfo);
        model.addAttribute("popcornFlavors", popcornFlavors);
        model.addAttribute("drinkSizes", drinkSizes);

        return "booking/confirm";
    }

    // ======================================================
    // API ÁP DỤNG MÃ GIẢM GIÁ (VOUCHER)
    // ======================================================
    @PostMapping("/apply-promotion")
    @ResponseBody
    public Map<String, Object> applyPromotion(@RequestBody Map<String, String> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String code = request.get("code").trim().toUpperCase();
            BigDecimal totalAmount = new BigDecimal(request.get("totalAmount"));
            BigDecimal membershipDiscount = new BigDecimal(request.getOrDefault("membershipDiscount", "0"));

            Optional<Promotion> promoOpt = promotionRepository.findByCode(code);
            if (promoOpt.isEmpty()) {
                result.put("valid", false);
                result.put("message", "Mã giảm giá không tồn tại!");
                return result;
            }

            Promotion promo = promoOpt.get();
            if (!promo.isValid()) {
                result.put("valid", false);
                result.put("message", "Mã giảm giá đã hết hạn hoặc đã dùng hết!");
                return result;
            }

            // Tính giảm giá promotion
            BigDecimal promoDiscount = totalAmount.multiply(promo.getDiscountPercent())
                    .divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.FLOOR);
            if (promo.getMaxDiscount() != null && promoDiscount.compareTo(promo.getMaxDiscount()) > 0) {
                promoDiscount = promo.getMaxDiscount();
            }

            BigDecimal newFinalAmount = totalAmount.subtract(membershipDiscount).subtract(promoDiscount);
            if (newFinalAmount.compareTo(BigDecimal.ZERO) < 0) newFinalAmount = BigDecimal.ZERO;

            result.put("valid", true);
            result.put("promoName", promo.getName());
            result.put("discountPercent", promo.getDiscountPercent());
            result.put("discountAmount", promoDiscount);
            result.put("newFinalAmount", newFinalAmount);
            result.put("message", "Áp dụng mã " + code + " thành công! Giảm " + promo.getDiscountPercent() + "%");
        } catch (Exception e) {
            result.put("valid", false);
            result.put("message", "Lỗi: " + e.getMessage());
        }
        return result;
    }

    // ======================================================
    // BƯỚC 4 (MỚI): XỬ LÝ THANH TOÁN - PHASE 6
    // ======================================================

    /**
     * Xử lý chọn phương thức thanh toán
     * 
     * Tạo booking PENDING trước → chờ thanh toán:
     * - VNPAY: redirect đến cổng VNPay
     * - BANK_TRANSFER: hiển thị QR chuyển khoản MB Bank
     */
    @PostMapping("/process")
    public String processPayment(@RequestParam Long showtimeId,
                                 @RequestParam List<Long> seatIds,
                                 @RequestParam(required = false) List<Long> comboIds,
                                 @RequestParam(required = false) List<Integer> comboQuantities,
                                 @RequestParam String paymentMethod,
                                 @RequestParam(required = false) String promotionCode,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 HttpServletRequest request,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user"));
        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy suất chiếu"));

        // === Tạo booking code unique ===
        String bookingCode = "CB" + System.currentTimeMillis();

        // === Kiểm tra pre-sale ===
        boolean isPreSale = Boolean.TRUE.equals(showtime.getIsPreSale());
        BookingStatus initialStatus = isPreSale ? BookingStatus.PRE_BOOKED : BookingStatus.PENDING;

        // === Tạo booking ===
        Booking booking = Booking.builder()
                .bookingCode(bookingCode)
                .user(user)
                .showtime(showtime)
                .status(initialStatus)
                .paymentStatus(PaymentStatus.UNPAID)     // Chưa trả tiền
                .paymentMethod(PaymentMethod.valueOf(paymentMethod))
                .expiredAt(isPreSale ? showtime.getStartTime() : LocalDateTime.now().plusMinutes(15))
                .build();

        // === Tính tiền ghế + thêm BookingSeat (Dynamic Pricing) ===
        BigDecimal dynamicPrice = pricingService.calculateDynamicPrice(showtime.getBasePrice(), showtime.getStartTime());
        BigDecimal seatTotal = BigDecimal.ZERO;
        for (Long seatId : seatIds) {
            Seat seat = seatRepository.findById(seatId).orElse(null);
            if (seat != null) {
                BigDecimal seatPrice = dynamicPrice
                        .multiply(BigDecimal.valueOf(seat.getType().getPriceMultiplier()));
                seatTotal = seatTotal.add(seatPrice);

                BookingSeat bs = BookingSeat.builder()
                        .booking(booking)
                        .seat(seat)
                        .price(seatPrice)
                        .build();
                booking.getBookingSeats().add(bs);
            }
        }

        // === Tính tiền combo + thêm BookingCombo ===
        BigDecimal comboTotal = BigDecimal.ZERO;
        if (comboIds != null && comboQuantities != null) {
            for (int i = 0; i < comboIds.size(); i++) {
                if (comboQuantities.get(i) > 0) {
                    Combo combo = comboRepository.findById(comboIds.get(i)).orElse(null);
                    if (combo != null) {
                        BigDecimal price = combo.getPrice()
                                .multiply(BigDecimal.valueOf(comboQuantities.get(i)));
                        comboTotal = comboTotal.add(price);

                        BookingCombo bc = BookingCombo.builder()
                                .booking(booking)
                                .combo(combo)
                                .quantity(comboQuantities.get(i))
                                .price(price)
                                .build();
                        booking.getBookingCombos().add(bc);
                    }
                }
            }
        }

        BigDecimal totalAmount = seatTotal.add(comboTotal);
        booking.setTotalAmount(totalAmount);

        // === ÁP DỤNG GIẢM GIÁ THÀNH VIÊN ===
        int membershipPercent = user.getMembershipTier().getDiscountPercent();
        BigDecimal membershipDiscount = totalAmount.multiply(BigDecimal.valueOf(membershipPercent))
                .divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.FLOOR);

        // === ÁP DỤNG MÃ KHUYẾN MÃI (nếu có) ===
        BigDecimal promoDiscount = BigDecimal.ZERO;
        if (promotionCode != null && !promotionCode.isBlank()) {
            Optional<Promotion> promoOpt = promotionRepository.findByCode(promotionCode.trim().toUpperCase());
            if (promoOpt.isPresent() && promoOpt.get().isValid()) {
                Promotion promo = promoOpt.get();
                promoDiscount = totalAmount.multiply(promo.getDiscountPercent())
                        .divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.FLOOR);
                if (promo.getMaxDiscount() != null && promoDiscount.compareTo(promo.getMaxDiscount()) > 0) {
                    promoDiscount = promo.getMaxDiscount();
                }
                // Tăng số lần dùng
                promo.setUsedCount(promo.getUsedCount() + 1);
                promotionRepository.save(promo);
                booking.setPromotionCode(promotionCode.trim().toUpperCase());
                log.info("🎁 Áp dụng mã khuyến mãi: {} - Giảm {}₫", promotionCode, promoDiscount);
            }
        }

        BigDecimal totalDiscount = membershipDiscount.add(promoDiscount);
        BigDecimal finalAmount = totalAmount.subtract(totalDiscount);
        if (finalAmount.compareTo(BigDecimal.ZERO) < 0) finalAmount = BigDecimal.ZERO;
        booking.setDiscount(totalDiscount);
        booking.setFinalAmount(finalAmount);

        // Lưu booking vào database
        bookingRepository.save(booking);
        log.info("📋 Tạo booking PENDING: {} - Tổng: {}₫ - Giảm: {}₫ - Thanh toán: {}₫ - Phương thức: {}",
                bookingCode, totalAmount, totalDiscount, finalAmount, paymentMethod);

        // === PHÂN LUỒNG THEO PHƯƠNG THỨC THANH TOÁN ===
        if ("VNPAY".equals(paymentMethod)) {
            // Tạo URL thanh toán VNPay
            String vnpayUrl = vnPayService.createPaymentUrl(
                    bookingCode,
                    finalAmount.longValue(),
                    "Thanh toan ve xem phim CineBook - " + bookingCode,
                    request
            );
            log.info("🔗 Redirect đến VNPay: {}", bookingCode);
            
            // Hiển thị trang trung gian chuyên nghiệp trước khi redirect sang VNPay
            // Trang này hiện tóm tắt đơn hàng + loading animation + tự redirect sau 3 giây
            model.addAttribute("booking", booking);
            model.addAttribute("vnpayUrl", vnpayUrl);
            return "booking/vnpay-redirect";

        } else {
            // BANK_TRANSFER: Hiển thị trang QR chuyển khoản
            return "redirect:/bookings/bank-transfer/" + bookingCode;
        }
    }

    // ======================================================
    // VNPAY CALLBACK - VNPay gọi URL này sau khi thanh toán
    // ======================================================
    /**
     * VNPay Return URL - Xử lý kết quả thanh toán từ VNPay
     * 
     * Sau khi user thanh toán trên VNPay, VNPay redirect về URL này
     * kèm theo các params: vnp_ResponseCode, vnp_TxnRef, vnp_SecureHash...
     */
    @GetMapping("/vnpay-return")
    public String vnpayReturn(@RequestParam Map<String, String> params,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        log.info("📥 VNPay callback: {}", params);

        // Lấy mã booking từ vnp_TxnRef
        String bookingCode = params.get("vnp_TxnRef");
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy booking: " + bookingCode));

        // Xác minh chữ ký (chống giả mạo)
        boolean isValid = vnPayService.validatePaymentResponse(params);
        boolean isSuccess = vnPayService.isPaymentSuccess(params);

        if (isValid && isSuccess) {
            // ✅ Thanh toán thành công
            booking.setStatus(BookingStatus.CONFIRMED);
            booking.setPaymentStatus(PaymentStatus.PAID);
            bookingRepository.save(booking);

            // 🎯 Tích điểm Loyalty cho user
            User bookingUser = booking.getUser();
            bookingUser.addPoints(booking.getFinalAmount().longValue());
            userRepository.save(bookingUser);
            log.info("🎯 Tích điểm: {} +{}đ → {} điểm ({})",
                    bookingUser.getUsername(), booking.getFinalAmount(),
                    bookingUser.getLoyaltyPoints(), bookingUser.getMembershipTier());

            // 🔔 Tạo thông báo đặt vé thành công
            createBookingNotification(bookingUser, booking);

            // 📧 Gửi email xác nhận vé
            emailService.sendBookingConfirmation(booking);

            return "redirect:/bookings/success/" + bookingCode;

        } else {
            // ❌ Thanh toán thất bại
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setPaymentStatus(PaymentStatus.FAILED);
            bookingRepository.save(booking);

            String responseCode = params.get("vnp_ResponseCode");
            log.warn("❌ VNPay thanh toán thất bại: {} - Mã lỗi: {}", bookingCode, responseCode);

            redirectAttributes.addFlashAttribute("error",
                    "Thanh toán thất bại! Mã lỗi: " + responseCode);
            return "redirect:/bookings/payment-failed/" + bookingCode;
        }
    }

    // ======================================================
    // QR CHUYỂN KHOẢN MB BANK
    // ======================================================
    /**
     * Trang hiển thị QR chuyển khoản ngân hàng
     * Dùng VietQR API để tạo mã QR tự động
     */
    @GetMapping("/bank-transfer/{bookingCode}")
    public String bankTransfer(@PathVariable String bookingCode, Model model) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn đặt vé"));

        // Chuyển trạng thái sang PENDING_VERIFICATION để SepayService bắt đầu kiểm tra giao dịch
        if (booking.getStatus() == BookingStatus.PENDING) {
            booking.setStatus(BookingStatus.PENDING_VERIFICATION);
            bookingRepository.save(booking);
            log.info("⏳ Đơn {} → PENDING_VERIFICATION (chờ SePay phát hiện chuyển khoản)", bookingCode);
        }

        // Tạo URL QR VietQR cho MB Bank
        // Format: https://img.vietqr.io/image/{BANK}-{STK}-compact2.png?amount=X&addInfo=Y
        String qrUrl = String.format(
                "https://img.vietqr.io/image/MB-0974114657-compact2.png?amount=%d&addInfo=%s&accountName=%s",
                booking.getFinalAmount().longValue(),
                "CineBook " + bookingCode,                    // Nội dung chuyển khoản
                "TRAN NGUYEN MINH AN"                          // Tên chủ tài khoản
        );

        model.addAttribute("booking", booking);
        model.addAttribute("qrUrl", qrUrl);
        model.addAttribute("bankName", "MB Bank");
        model.addAttribute("accountNumber", "0974114657");
        model.addAttribute("accountName", "TRAN NGUYEN MINH AN");
        model.addAttribute("transferContent", "CineBook " + bookingCode);

        return "booking/bank-transfer";
    }

    /**
     * API xác nhận đã chuyển khoản (Admin hoặc tự động)
     * Trong demo: User bấm nút "Tôi đã chuyển khoản" → tự động xác nhận
     */
    /**
     * User bấm "Tôi đã chuyển khoản" → Chuyển trạng thái sang CHỜ XÁC NHẬN
     * 
     * QUAN TRỌNG: Đơn hàng CHƯA được xác nhận ngay lập tức!
     * Admin/Staff phải kiểm tra app ngân hàng thấy tiền thật đã vào
     * rồi mới bấm "Xác nhận đã nhận tiền" trên trang Quản trị.
     * Lúc đó hệ thống mới xuất vé + gửi email cho khách.
     */
    @PostMapping("/confirm-transfer/{bookingCode}")
    public String confirmBankTransfer(@PathVariable String bookingCode,
                                       RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn đặt vé"));

        // Chuyển sang trạng thái "Chờ xác nhận" - CHƯA xuất vé
        booking.setStatus(BookingStatus.PENDING_VERIFICATION);
        // paymentStatus vẫn là UNPAID cho đến khi Admin xác nhận
        bookingRepository.save(booking);

        log.info("⏳ Đơn {} chuyển sang CHỜ XÁC NHẬN - Đợi Admin/Staff kiểm tra tiền thật", bookingCode);
        
        // Redirect sang trang "Chờ xác nhận" thay vì trang "Thành công"
        return "redirect:/bookings/pending-verification/" + bookingCode;
    }

    /**
     * Trang hiển thị cho khách hàng: "Đang chờ xác nhận thanh toán"
     * Khách sẽ thấy trang này sau khi bấm "Tôi đã chuyển khoản"
     */
    @GetMapping("/pending-verification/{bookingCode}")
    public String pendingVerification(@PathVariable String bookingCode, Model model) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn đặt vé"));
        model.addAttribute("booking", booking);
        return "booking/pending-verification";
    }

    /**
     * API CHO ADMIN/STAFF: Xác nhận đã nhận tiền chuyển khoản
     * 
     * Chỉ Admin/Staff mới có quyền gọi endpoint này.
     * Khi Admin kiểm tra app ngân hàng thấy tiền đã vào → bấm "Xác nhận" trên Dashboard
     * → Hệ thống xuất vé + tích điểm + gửi email cho khách.
     */
    @PostMapping("/admin/verify-transfer/{bookingCode}")
    public String adminVerifyTransfer(@PathVariable String bookingCode,
                                       RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn đặt vé"));

        if (booking.getStatus() != BookingStatus.PENDING_VERIFICATION) {
            redirectAttributes.addFlashAttribute("error", "Đơn hàng không ở trạng thái chờ xác nhận!");
            return "redirect:/admin/dashboard";
        }

        // ✅ Xác nhận thanh toán thành công - XUẤT VÉ
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentStatus(PaymentStatus.PAID);
        bookingRepository.save(booking);

        // 🎯 Tích điểm Loyalty cho user
        User bookingUser = booking.getUser();
        bookingUser.addPoints(booking.getFinalAmount().longValue());
        userRepository.save(bookingUser);
        log.info("🎯 Tích điểm: {} +{}đ → {} điểm ({})",
                bookingUser.getUsername(), booking.getFinalAmount(),
                bookingUser.getLoyaltyPoints(), bookingUser.getMembershipTier());

        // 🔔 Tạo thông báo đặt vé thành công
        createBookingNotification(bookingUser, booking);

        // 📧 Gửi email xác nhận vé
        emailService.sendBookingConfirmation(booking);

        log.info("✅ Admin xác nhận chuyển khoản: {} → CONFIRMED", bookingCode);
        redirectAttributes.addFlashAttribute("success",
                "Đã xác nhận thanh toán cho đơn " + bookingCode + "! Vé đã được gửi cho khách.");
        return "redirect:/admin/dashboard";
    }

    // ======================================================
    // TRANG THANH TOÁN THẤT BẠI
    // ======================================================
    @GetMapping("/payment-failed/{bookingCode}")
    public String paymentFailed(@PathVariable String bookingCode, Model model) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn đặt vé"));
        model.addAttribute("booking", booking);
        return "booking/payment-failed";
    }

    // ======================================================
    // TRANG THÀNH CÔNG + LỊCH SỬ
    // ======================================================
    @GetMapping("/success/{bookingCode}")
    public String bookingSuccess(@PathVariable String bookingCode, Model model) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn đặt vé"));
        model.addAttribute("booking", booking);
        // QR Code vé điện tử
        String qrCode = qrCodeService.generateQRCodeBase64(bookingCode);
        model.addAttribute("qrCode", qrCode);
        return "booking/success";
    }

    @GetMapping("/history")
    public String bookingHistory(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user"));
        List<Booking> bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        model.addAttribute("bookings", bookings);
        return "booking/history";
    }

    /** 🔔 Helper: Tạo thông báo khi đặt vé thành công */
    private void createBookingNotification(User user, Booking booking) {
        try {
            Notification notification = Notification.builder()
                    .user(user)
                    .title("🎬 Đặt vé thành công!")
                    .message("Mã vé: " + booking.getBookingCode()
                            + " - " + booking.getShowtime().getMovie().getTitle())
                    .type("BOOKING_SUCCESS")
                    .link("/bookings/success/" + booking.getBookingCode())
                    .build();
            notificationRepository.save(notification);
            log.info("🔔 Thông báo đặt vé: {} → {}", user.getUsername(), booking.getBookingCode());
        } catch (Exception e) {
            log.warn("⚠️ Không thể tạo thông báo: {}", e.getMessage());
        }
    }

    // ======================================================
    // HỦY VÉ / HOÀN TIỀN (Feature B6)
    // ======================================================

    /**
     * Hủy vé đã đặt
     * - Chỉ cho hủy vé có status CONFIRMED
     * - Chỉ cho hủy trước 2 giờ so với giờ chiếu
     * - Hoàn lại loyalty points cho user
     * - Tạo notification thông báo hủy
     */
    @PostMapping("/cancel/{bookingCode}")
    public String cancelBooking(@PathVariable String bookingCode,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            User user = userRepository.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy user"));

            Booking booking = bookingRepository.findByBookingCode(bookingCode)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn đặt vé: " + bookingCode));

            // Kiểm tra quyền sở hữu
            if (!booking.getUser().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "Bạn không có quyền hủy vé này!");
                return "redirect:/bookings/history";
            }

            // Chỉ cho hủy CONFIRMED
            if (booking.getStatus() != BookingStatus.CONFIRMED) {
                redirectAttributes.addFlashAttribute("error",
                        "Chỉ có thể hủy vé đã xác nhận! Trạng thái hiện tại: " + booking.getStatus());
                return "redirect:/bookings/history";
            }

            // Kiểm tra thời gian: phải trước 2 giờ so với giờ chiếu
            LocalDateTime showStart = booking.getShowtime().getStartTime();
            LocalDateTime cancelDeadline = showStart.minusHours(2);
            if (LocalDateTime.now().isAfter(cancelDeadline)) {
                redirectAttributes.addFlashAttribute("error",
                        "Không thể hủy vé trong vòng 2 giờ trước giờ chiếu! Hạn hủy: " +
                                cancelDeadline.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
                return "redirect:/bookings/history";
            }

            // ✅ Hủy vé
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setPaymentStatus(PaymentStatus.REFUNDED);
            bookingRepository.save(booking);

            // 💰 Hoàn lại loyalty points
            int refundPoints = (int) (booking.getFinalAmount().longValue() / 1000); // 1.000đ = 1 điểm
            if (refundPoints > 0 && user.getLoyaltyPoints() >= refundPoints) {
                user.setLoyaltyPoints(user.getLoyaltyPoints() - refundPoints);
                user.setTotalPoints(user.getTotalPoints() - refundPoints);
                userRepository.save(user);
                log.info("💰 Hoàn {} điểm cho {}", refundPoints, user.getUsername());
            }

            // 🔔 Tạo thông báo hủy vé
            try {
                Notification notification = Notification.builder()
                        .user(user)
                        .title("🔴 Đã hủy vé")
                        .message("Mã vé " + bookingCode + " - " + booking.getShowtime().getMovie().getTitle()
                                + " đã được hủy. Hoàn " + refundPoints + " điểm.")
                        .type("BOOKING_CANCELLED")
                        .link("/bookings/history")
                        .build();
                notificationRepository.save(notification);
            } catch (Exception e) {
                log.warn("⚠️ Lỗi tạo notification hủy vé: {}", e.getMessage());
            }

            log.info("❌ Hủy vé: {} → {} (hoàn {} điểm)", user.getUsername(), bookingCode, refundPoints);
            redirectAttributes.addFlashAttribute("success",
                    "Hủy vé " + bookingCode + " thành công! Hoàn " + refundPoints + " điểm thành viên.");

        } catch (Exception e) {
            log.error("❌ Lỗi hủy vé: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("error", "Lỗi: " + e.getMessage());
        }

        return "redirect:/bookings/history";
    }

    // ========================================================
    // API: Kiểm tra trạng thái thanh toán (Frontend Polling)
    // ========================================================
    /**
     * API REST cho Frontend gọi mỗi 3 giây để kiểm tra:
     * "Thanh toán chuyển khoản đã được xác nhận chưa?"
     * 
     * - Nếu CONFIRMED → Frontend tự redirect sang trang thành công
     * - Nếu PENDING_VERIFICATION → Frontend tiếp tục chờ
     * 
     * Endpoint: GET /bookings/api/check-payment/{bookingCode}
     * Response: { "confirmed": true/false, "bookingCode": "CB..." }
     */
    @GetMapping("/api/check-payment/{bookingCode}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> checkPaymentStatus(@PathVariable String bookingCode) {
        Map<String, Object> response = new HashMap<>();
        response.put("bookingCode", bookingCode);
        response.put("confirmed", sepayService.isPaymentConfirmed(bookingCode));
        return ResponseEntity.ok(response);
    }
}
