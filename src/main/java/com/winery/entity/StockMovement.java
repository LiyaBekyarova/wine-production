package com.winery.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stock_movements", indexes = @Index(columnList = "itemType, createdAt"))
@Getter
@Setter
@NoArgsConstructor
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ItemType itemType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MovementReason reason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grape_variety_id")
    private GrapeVariety grapeVariety;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bottle_type_id")
    private BottleType bottleType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wine_type_id")
    private WineType wineType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity;

    @Column(nullable = false, length = 50)
    private String username;

    public String getItemName() {
        if (itemType == ItemType.GRAPE) {
            return grapeVariety.getName();
        }
        if (itemType == ItemType.BOTTLE) {
            return bottleType.getVolumeMl() + " ml";
        }
        return wineType.getName() + ", " + bottleType.getVolumeMl() + " ml";
    }
}
