package com.winery.model;

public enum Role {
    ADMIN("Администратор"),
    OPERATOR("Оператор (винопроизводител)"),
    WAREHOUSE_KEEPER("Домакин на склада");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
