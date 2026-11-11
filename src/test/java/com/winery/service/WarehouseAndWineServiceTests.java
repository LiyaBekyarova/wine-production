package com.winery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.GrapeCategory;
import com.winery.model.GrapeVariety;
import com.winery.model.ItemType;
import com.winery.model.WineType;
import com.winery.repository.StockMovementRepository;

@SpringBootTest
@Transactional
class WarehouseAndWineServiceTests {

    @Autowired
    private WarehouseService warehouse;

    @Autowired
    private WineService wines;

    @Autowired
    private StockMovementRepository movements;

    @Test
    void fourBottleTypesExistAfterStartup() {
        assertThat(warehouse.listBottles()).extracting("volumeMl").containsExactly(750, 375, 200, 187);
    }

    @Test
    void registeringGrapeWithInitialStockRecordsMovement() {
        GrapeVariety merlot = warehouse.registerGrape("Мерло", GrapeCategory.RED, new BigDecimal("0.7"),
                new BigDecimal("100"), new BigDecimal("500"), "keeper");
        warehouse.addGrapeStock(merlot.getId(), new BigDecimal("250.5"), "keeper");

        assertThat(merlot.getQuantityKg()).isEqualByComparingTo("750.5");
        assertThat(movements.findByTypeBefore(ItemType.GRAPE, LocalDateTime.now().plusMinutes(1)))
                .filteredOn(m -> m.getGrapeVariety().equals(merlot))
                .extracting(m -> m.getQuantity().stripTrailingZeros())
                .containsExactly(new BigDecimal("500").stripTrailingZeros(), new BigDecimal("250.5"));
    }

    @Test
    void duplicateGrapeNameIsRejected() {
        warehouse.registerGrape("Мавруд", GrapeCategory.RED, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, "k");

        assertThatThrownBy(() -> warehouse.registerGrape("мавруд", GrapeCategory.RED, BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ZERO, "k")).isInstanceOf(BusinessException.class);
    }

    @Test
    void negativeStockIntakeIsRejected() {
        GrapeVariety g = warehouse.registerGrape("Памид", GrapeCategory.RED, BigDecimal.ONE, BigDecimal.ZERO,
                BigDecimal.ZERO, "k");

        assertThatThrownBy(() -> warehouse.addGrapeStock(g.getId(), new BigDecimal("-5"), "k"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void wineLitersPerBatchFollowTheRecipe() {
        GrapeVariety cabernet = warehouse.registerGrape("Каберне", GrapeCategory.RED, new BigDecimal("0.7"),
                BigDecimal.ZERO, BigDecimal.ZERO, "k");
        GrapeVariety syrah = warehouse.registerGrape("Сира", GrapeCategory.RED, new BigDecimal("0.6"),
                BigDecimal.ZERO, BigDecimal.ZERO, "k");

        WineType cuvee = wines.create("Кюве", Map.of(cabernet.getId(), new BigDecimal("100"),
                syrah.getId(), new BigDecimal("50")), "op");

        assertThat(cuvee.getLitersPerBatch()).isEqualByComparingTo("100");
    }

    @Test
    void wineWithoutRecipeIsRejected() {
        assertThatThrownBy(() -> wines.create("Празно", Map.of(), "op")).isInstanceOf(BusinessException.class);
    }
}
