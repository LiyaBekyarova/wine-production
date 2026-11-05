package com.winery.model;

import java.math.BigDecimal;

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
@Table(name = "wine_recipe_items",
        uniqueConstraints = @UniqueConstraint(columnNames = {"wine_type_id", "grape_variety_id"}))
public class WineRecipeItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wine_type_id")
    private WineType wineType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grape_variety_id")
    private GrapeVariety grapeVariety;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantityKg;

    protected WineRecipeItem() {
    }

    public WineRecipeItem(WineType wineType, GrapeVariety grapeVariety, BigDecimal quantityKg) {
        this.wineType = wineType;
        this.grapeVariety = grapeVariety;
        this.quantityKg = quantityKg;
    }

    public Long getId() {
        return id;
    }

    public WineType getWineType() {
        return wineType;
    }

    public GrapeVariety getGrapeVariety() {
        return grapeVariety;
    }

    public BigDecimal getQuantityKg() {
        return quantityKg;
    }
}
