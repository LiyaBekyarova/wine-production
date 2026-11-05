package com.winery.model;

public enum GrapeCategory {
    WHITE("Бяло"),
    RED("Черно");

    private final String label;

    GrapeCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
