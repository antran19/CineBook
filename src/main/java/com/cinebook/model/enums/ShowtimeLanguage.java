package com.cinebook.model.enums;

/**
 * Ngôn ngữ/phụ đề của suất chiếu
 */
public enum ShowtimeLanguage {
    SUBTITLED("Phụ đề Tiếng Việt"),
    DUBBED("Thuyết minh"),
    ORIGINAL("Nguyên bản (không phụ đề)");

    private final String displayName;

    ShowtimeLanguage(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}
