package com.winery.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "bottled_wine_stock",
        uniqueConstraints = @UniqueConstraint(columnNames = {"wine_type_id", "bottle_type_id"}))
public class BottledWineStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wine_type_id")
    private WineType wineType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bottle_type_id")
    private BottleType bottleType;

    @Column(nullable = false)
    private int quantity;

    protected BottledWineStock() {
    }

    public BottledWineStock(WineType wineType, BottleType bottleType) {
        this.wineType = wineType;
        this.bottleType = bottleType;
    }

    public Long getId() {
        return id;
    }

    public WineType getWineType() {
        return wineType;
    }

    public BottleType getBottleType() {
        return bottleType;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
