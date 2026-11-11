package com.winery.model;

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

@Entity
@Table(name = "stock_movements", indexes = @Index(columnList = "itemType, createdAt"))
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

    protected StockMovement() {
    }

    private StockMovement(ItemType itemType, MovementReason reason, BigDecimal quantity, String username,
            LocalDateTime createdAt) {
        this.itemType = itemType;
        this.reason = reason;
        this.quantity = quantity;
        this.username = username;
        this.createdAt = createdAt;
    }

    public static StockMovement grape(GrapeVariety variety, BigDecimal quantity, MovementReason reason,
            String username, LocalDateTime at) {
        StockMovement m = new StockMovement(ItemType.GRAPE, reason, quantity, username, at);
        m.grapeVariety = variety;
        return m;
    }

    public static StockMovement bottle(BottleType bottleType, int quantity, MovementReason reason,
            String username, LocalDateTime at) {
        StockMovement m = new StockMovement(ItemType.BOTTLE, reason, BigDecimal.valueOf(quantity), username, at);
        m.bottleType = bottleType;
        return m;
    }

    public static StockMovement bottledWine(WineType wineType, BottleType bottleType, int quantity,
            String username, LocalDateTime at) {
        StockMovement m = new StockMovement(ItemType.BOTTLED_WINE, MovementReason.BOTTLING,
                BigDecimal.valueOf(quantity), username, at);
        m.wineType = wineType;
        m.bottleType = bottleType;
        return m;
    }

    public String getItemName() {
        return switch (itemType) {
            case GRAPE -> grapeVariety.getName();
            case BOTTLE -> bottleType.getVolumeMl() + " ml";
            case BOTTLED_WINE -> wineType.getName() + ", " + bottleType.getVolumeMl() + " ml";
        };
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public ItemType getItemType() {
        return itemType;
    }

    public MovementReason getReason() {
        return reason;
    }

    public GrapeVariety getGrapeVariety() {
        return grapeVariety;
    }

    public BottleType getBottleType() {
        return bottleType;
    }

    public WineType getWineType() {
        return wineType;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUsername() {
        return username;
    }
}
