package com.cinebook.model.enums;

public enum ScreenType {
    STANDARD_2D("2D"),
    STANDARD_3D("3D"),
    IMAX("IMAX"),
    FOUR_DX("4DX"),
    SCREENX("ScreenX"),
    CINE_FOREST("Cine & Forest"),
    STARIUM("Starium"),
    GOLD_CLASS("Gold Class");

    private final String displayName;

    ScreenType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
