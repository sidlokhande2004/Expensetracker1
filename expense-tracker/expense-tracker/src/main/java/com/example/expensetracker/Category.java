package com.example.expensetracker;

import java.util.Optional;

public enum Category {
    FOOD("Food"), TRAVEL("Travel"), OTHER("Other");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Optional<Category> fromLabel(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String v = value.trim();
        for (Category c : values()) {
            if (c.label.equalsIgnoreCase(v)) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }
}
