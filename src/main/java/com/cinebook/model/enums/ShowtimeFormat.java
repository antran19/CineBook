package com.cinebook.model.enums;

/**
 * Định dạng chiếu phim - theo chuẩn CGV Cinemas
 */
public enum ShowtimeFormat {
    TWO_D("2D", 1.0),
    THREE_D("3D", 1.33),            // ~+33% so với 2D
    IMAX_2D("IMAX 2D", 1.8),       // ~+80%
    IMAX_3D("IMAX 3D", 2.0),       // ~+100%
    FOUR_DX("4DX", 2.13),          // ~+113%
    SCREENX("ScreenX", 1.6),       // ~+60%
    CINE_FOREST("Cine & Forêt", 2.2), // ~+120% (rạp cao cấp)
    STARIUM("Starium", 1.87),      // ~+87%
    GOLD_CLASS("Gold Class", 3.0); // ~+200% (rạp VIP)

    private final String displayName;
    private final double priceMultiplier; // Hệ số giá so với basePrice

    ShowtimeFormat(String displayName, double priceMultiplier) {
        this.displayName = displayName;
        this.priceMultiplier = priceMultiplier;
    }

    public String getDisplayName() { return displayName; }
    public double getPriceMultiplier() { return priceMultiplier; }
}
