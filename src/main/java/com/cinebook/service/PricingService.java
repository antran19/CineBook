package com.cinebook.service;

import com.cinebook.model.enums.ShowtimeFormat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.util.Set;

/**
 * PricingService — Tính giá vé kiểu CGV Cinemas
 * 
 * BẢNG GIÁ THAM KHẢO CGV (VND):
 * ┌──────────────┬─────────┬──────────┬──────────┐
 * │ Định dạng    │ Ngày TH │ Cuối tuần│ Ngày lễ  │
 * ├──────────────┼─────────┼──────────┼──────────┤
 * │ 2D           │  75,000 │  90,000  │ 110,000  │
 * │ 3D           │ 100,000 │ 120,000  │ 145,000  │
 * │ IMAX 2D      │ 135,000 │ 165,000  │ 200,000  │
 * │ IMAX 3D      │ 150,000 │ 180,000  │ 220,000  │
 * │ 4DX          │ 160,000 │ 190,000  │ 230,000  │
 * │ ScreenX      │ 120,000 │ 145,000  │ 175,000  │
 * │ Cine&Forêt   │ 165,000 │ 200,000  │ 240,000  │
 * │ Gold Class   │ 225,000 │ 270,000  │ 330,000  │
 * └──────────────┴─────────┴──────────┴──────────┘
 * 
 * Hệ số ghế: Standard x1.0 | VIP x1.5 | Couple x2.0 | Sweetbox x2.5
 * Thứ 3 vui vẻ: -20% | Suất sớm (<12h): -10% | Suất muộn (>=21h): +15%
 */
@Service
@Slf4j
public class PricingService {

    // Danh sách ngày lễ (tháng/ngày)
    private static final Set<MonthDay> HOLIDAYS = Set.of(
            MonthDay.of(1, 1),   // Tết Dương lịch
            MonthDay.of(4, 30),  // Ngày Giải phóng
            MonthDay.of(5, 1),   // Quốc tế Lao động
            MonthDay.of(9, 2),   // Quốc khánh
            MonthDay.of(12, 24), // Giáng sinh Eve
            MonthDay.of(12, 25), // Giáng sinh
            MonthDay.of(2, 14),  // Valentine
            MonthDay.of(10, 20)  // Phụ nữ Việt Nam
    );

    /**
     * Tính giá vé sau khi áp dụng dynamic pricing
     * @param basePrice giá gốc
     * @param showDateTime thời gian chiếu
     * @return giá sau điều chỉnh
     */
    public BigDecimal calculateDynamicPrice(BigDecimal basePrice, LocalDateTime showDateTime) {
        double multiplier = 1.0;
        String reason = "Bình thường";

        LocalDate date = showDateTime.toLocalDate();
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        int hour = showDateTime.getHour();
        MonthDay monthDay = MonthDay.from(date);

        // 1. Ngày lễ (ưu tiên cao nhất)
        if (HOLIDAYS.contains(monthDay)) {
            multiplier = 1.5;
            reason = "Ngày lễ (+50%)";
        }
        // 2. Thứ 3 vui vẻ
        else if (dayOfWeek == DayOfWeek.TUESDAY) {
            multiplier = 0.8;
            reason = "Thứ Ba vui vẻ (-20%)";
        }
        // 3. Cuối tuần (T6, T7, CN)
        else if (dayOfWeek == DayOfWeek.FRIDAY || dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
            multiplier = 1.3;
            reason = "Cuối tuần (+30%)";
        }

        // 4. Bonus: Suất sớm/muộn (cộng thêm)
        if (hour < 12) {
            multiplier -= 0.1;
            reason += " | Suất sớm (-10%)";
        } else if (hour >= 21) {
            multiplier += 0.15;
            reason += " | Suất muộn (+15%)";
        }

        BigDecimal finalPrice = basePrice.multiply(BigDecimal.valueOf(multiplier));
        // Làm tròn lên hàng nghìn
        finalPrice = finalPrice.divide(BigDecimal.valueOf(1000), 0, java.math.RoundingMode.CEILING)
                .multiply(BigDecimal.valueOf(1000));

        log.debug("💰 Dynamic Pricing: {} → {} ({})", basePrice, finalPrice, reason);
        return finalPrice;
    }

    /**
     * Tính giá vé đã bao gồm hệ số định dạng chiếu
     * basePrice được nhân với format multiplier trước, rồi mới áp dụng dynamic pricing
     */
    public BigDecimal calculateFormatPrice(BigDecimal basePrice, ShowtimeFormat format, LocalDateTime showDateTime) {
        // Bước 1: Áp hệ số định dạng chiếu
        double formatMultiplier = (format != null) ? format.getPriceMultiplier() : 1.0;
        BigDecimal formatPrice = basePrice.multiply(BigDecimal.valueOf(formatMultiplier));

        // Bước 2: Áp dynamic pricing (ngày/giờ)
        return calculateDynamicPrice(formatPrice, showDateTime);
    }

    /**
     * Lấy thông tin pricing cho hiển thị UI
     */
    public PricingInfo getPricingInfo(LocalDateTime showDateTime) {
        LocalDate date = showDateTime.toLocalDate();
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        MonthDay monthDay = MonthDay.from(date);
        int hour = showDateTime.getHour();

        if (HOLIDAYS.contains(monthDay)) {
            return new PricingInfo("holiday", "🎉 Ngày lễ", "+50%", "#FF4500");
        } else if (dayOfWeek == DayOfWeek.TUESDAY) {
            return new PricingInfo("happy_tuesday", "🎉 Thứ Ba vui vẻ", "-20%", "#00C853");
        } else if (dayOfWeek == DayOfWeek.FRIDAY || dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
            return new PricingInfo("weekend", "📅 Cuối tuần", "+30%", "#FF6B35");
        } else if (hour < 12) {
            return new PricingInfo("early", "🌅 Suất sớm", "-10%", "#2196F3");
        }
        return new PricingInfo("normal", "", "", "");
    }

    /**
     * Record chứa thông tin pricing cho UI
     */
    public record PricingInfo(String type, String label, String discount, String color) {}
}
