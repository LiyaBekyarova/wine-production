package com.winery.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.winery.entity.BottleType;
import com.winery.entity.GrapeVariety;
import com.winery.entity.ItemType;
import com.winery.entity.MovementReason;
import com.winery.entity.StockMovement;
import com.winery.entity.WineType;

final class StockMovementFactory {

    private StockMovementFactory() {
    }

    static StockMovement grape(GrapeVariety grapeVariety, BigDecimal quantity, MovementReason reason,
            String username) {
        StockMovement movement = base(ItemType.GRAPE, quantity, reason, username);
        movement.setGrapeVariety(grapeVariety);
        return movement;
    }

    static StockMovement bottle(BottleType bottleType, int quantity, MovementReason reason, String username) {
        StockMovement movement = base(ItemType.BOTTLE, BigDecimal.valueOf(quantity), reason, username);
        movement.setBottleType(bottleType);
        return movement;
    }

    static StockMovement bottledWine(WineType wineType, BottleType bottleType, int quantity, String username) {
        StockMovement movement = base(ItemType.BOTTLED_WINE, BigDecimal.valueOf(quantity),
                MovementReason.BOTTLING, username);
        movement.setWineType(wineType);
        movement.setBottleType(bottleType);
        return movement;
    }

    private static StockMovement base(ItemType itemType, BigDecimal quantity, MovementReason reason,
            String username) {
        StockMovement movement = new StockMovement();
        movement.setItemType(itemType);
        movement.setQuantity(quantity);
        movement.setReason(reason);
        movement.setUsername(username);
        movement.setCreatedAt(LocalDateTime.now());
        return movement;
    }
}
