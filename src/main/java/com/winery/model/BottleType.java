package com.winery.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bottle_types")
public class BottleType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private int volumeMl;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private int criticalMinimum;

    protected BottleType() {
    }

    public BottleType(int volumeMl) {
        this.volumeMl = volumeMl;
    }

    public Long getId() {
        return id;
    }

    public int getVolumeMl() {
        return volumeMl;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getCriticalMinimum() {
        return criticalMinimum;
    }

    public void setCriticalMinimum(int criticalMinimum) {
        this.criticalMinimum = criticalMinimum;
    }
}
