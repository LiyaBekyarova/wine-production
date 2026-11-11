package com.winery.model;

public enum ItemType {
    GRAPE("Сортове грозде", "кг"),
    BOTTLE("Видове бутилки", "бр."),
    BOTTLED_WINE("Бутилирани вина", "бр.");

    private final String label;
    private final String unit;

    ItemType(String label, String unit) {
        this.label = label;
        this.unit = unit;
    }

    public String getLabel() {
        return label;
    }

    public String getUnit() {
        return unit;
    }
}
