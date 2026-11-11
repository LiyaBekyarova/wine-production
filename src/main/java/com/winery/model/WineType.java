package com.winery.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "wine_types")
public class WineType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal bulkLiters = BigDecimal.ZERO;

    @OneToMany(mappedBy = "wineType", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WineRecipeItem> recipe = new ArrayList<>();

    protected WineType() {
    }

    public WineType(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getBulkLiters() {
        return bulkLiters;
    }

    public void setBulkLiters(BigDecimal bulkLiters) {
        this.bulkLiters = bulkLiters;
    }

    public BigDecimal getLitersPerBatch() {
        return recipe.stream()
                .map(i -> i.getQuantityKg().multiply(i.getGrapeVariety().getWineYieldLitersPerKg()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<WineRecipeItem> getRecipe() {
        return recipe;
    }

    public void addRecipeItem(WineRecipeItem item) {
        recipe.add(item);
    }
}
