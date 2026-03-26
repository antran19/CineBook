package com.cinebook.model.enums;

/**
 * Hạng thành viên CineBook (giống CGV Star, Lotte Cinema)
 * 
 * Tích điểm: Mỗi 1.000₫ chi tiêu = 1 điểm
 * Lên hạng: Dựa trên tổng điểm tích lũy
 * 
 * Quyền lợi:
 *   BRONZE   → Mới đăng ký, chưa có ưu đãi
 *   SILVER   → Giảm 5% giá vé
 *   GOLD     → Giảm 10% + Ưu tiên ghế VIP
 *   DIAMOND  → Giảm 15% + Free combo + Ưu tiên ghế VIP
 */
public enum MembershipTier {
    BRONZE(0, 0, "Đồng"),          // 0 - 499 điểm
    SILVER(500, 5, "Bạc"),         // 500 - 1999 điểm → giảm 5%
    GOLD(2000, 10, "Vàng"),        // 2000 - 4999 điểm → giảm 10%
    DIAMOND(5000, 15, "Kim Cương"); // 5000+ điểm → giảm 15%

    private final int requiredPoints;   // Điểm tối thiểu để đạt hạng
    private final int discountPercent;  // Phần trăm giảm giá vé
    private final String displayName;   // Tên hiển thị tiếng Việt

    MembershipTier(int requiredPoints, int discountPercent, String displayName) {
        this.requiredPoints = requiredPoints;
        this.discountPercent = discountPercent;
        this.displayName = displayName;
    }

    public int getRequiredPoints() { return requiredPoints; }
    public int getDiscountPercent() { return discountPercent; }
    public String getDisplayName() { return displayName; }

    /** Xác định hạng thành viên từ tổng điểm tích lũy */
    public static MembershipTier fromPoints(int totalPoints) {
        if (totalPoints >= DIAMOND.requiredPoints) return DIAMOND;
        if (totalPoints >= GOLD.requiredPoints) return GOLD;
        if (totalPoints >= SILVER.requiredPoints) return SILVER;
        return BRONZE;
    }
}
