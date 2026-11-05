package com.winery.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "grape_varieties")
public class GrapeVariety {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private GrapeCategory category;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantityKg = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 3)
    private BigDecimal wineYieldLitersPerKg;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal criticalMinimumKg = BigDecimal.ZERO;

    protected GrapeVariety() {
    }

    public GrapeVariety(String name, GrapeCategory category, BigDecimal wineYieldLitersPerKg) {
        this.name = name;
        this.category = category;
        this.wineYieldLitersPerKg = wineYieldLitersPerKg;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public GrapeCategory getCategory() {
        return category;
    }

    public BigDecimal getQuantityKg() {
        return quantityKg;
    }

    public void setQuantityKg(BigDecimal quantityKg) {
        this.quantityKg = quantityKg;
    }

    public BigDecimal getWineYieldLitersPerKg() {
        return wineYieldLitersPerKg;
    }

    public void setWineYieldLitersPerKg(BigDecimal wineYieldLitersPerKg) {
        this.wineYieldLitersPerKg = wineYieldLitersPerKg;
    }

    public BigDecimal getCriticalMinimumKg() {
        return criticalMinimumKg;
    }

    public void setCriticalMinimumKg(BigDecimal criticalMinimumKg) {
        this.criticalMinimumKg = criticalMinimumKg;
    }
}
