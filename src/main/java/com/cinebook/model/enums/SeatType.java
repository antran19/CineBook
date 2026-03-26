package com.cinebook.model.enums;

public enum SeatType {
    STANDARD("Ghế thường", 1.0),
    VIP("Ghế VIP", 1.5),
    COUPLE("Ghế đôi", 2.0),
    SWEETBOX("Sweetbox", 2.5);

    private final String displayName;
    private final double priceMultiplier;

    SeatType(String displayName, double priceMultiplier) {
        this.displayName = displayName;
        this.priceMultiplier = priceMultiplier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }
}
