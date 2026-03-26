package com.cinebook.model.enums;

public enum AgeRating {
    P("Phổ thông - Mọi lứa tuổi"),
    C13("Cấm trẻ em dưới 13 tuổi"),
    C16("Cấm trẻ em dưới 16 tuổi"),
    C18("Cấm người dưới 18 tuổi");

    private final String description;

    AgeRating(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public String getDisplayName() {
        return this.name();
    }
}
