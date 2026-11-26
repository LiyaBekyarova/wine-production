package com.winery.entity;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "wine_types")
@Getter
@Setter
@NoArgsConstructor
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

    public BigDecimal getLitersPerBatch() {
        BigDecimal liters = BigDecimal.ZERO;
        for (WineRecipeItem item : recipe) {
            liters = liters.add(item.getQuantityKg().multiply(item.getGrapeVariety().getWineYieldLitersPerKg()));
        }
        return liters;
    }
}
