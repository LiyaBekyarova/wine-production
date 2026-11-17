package com.winery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.BottleType;
import com.winery.model.GrapeCategory;
import com.winery.model.GrapeVariety;
import com.winery.model.WineType;

@SpringBootTest
@Transactional
class ProductionServiceTests {

    @Autowired
    private WarehouseService warehouse;

    @Autowired
    private WineService wines;

    @Autowired
    private ProductionService production;

    private GrapeVariety chardonnay;
    private WineType wine;
    private BottleType bottle750;
    private BottleType bottle375;

    @BeforeEach
    void setUp() {
        chardonnay = warehouse.registerGrape("Шардоне", GrapeCategory.WHITE, new BigDecimal("0.75"),
                BigDecimal.ZERO, new BigDecimal("250"), "keeper");
        wine = wines.create("Шардоне резерва", Map.of(chardonnay.getId(), new BigDecimal("100")), "op");
        bottle750 = bottle(750);
        bottle375 = bottle(375);
        warehouse.addBottleStock(bottle750.getId(), 50, "keeper");
        warehouse.addBottleStock(bottle375.getId(), 10, "keeper");
    }

    @Test
    void productionConsumesGrapesAndAddsBulkWine() {
        BigDecimal liters = production.produce(wine.getId(), 2, "op");

        assertThat(liters).isEqualByComparingTo("150");
        assertThat(chardonnay.getQuantityKg()).isEqualByComparingTo("50");
        assertThat(wine.getBulkLiters()).isEqualByComparingTo("150");
    }

    @Test
    void productionFailsWithoutEnoughGrapesAndChangesNothing() {
        assertThatThrownBy(() -> production.produce(wine.getId(), 3, "op"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Шардоне");

        assertThat(chardonnay.getQuantityKg()).isEqualByComparingTo("250");
        assertThat(wine.getBulkLiters()).isEqualByComparingTo("0");
    }

    @Test
    void suggestionIsLimitedByAvailableBottles() {
        production.produce(wine.getId(), 1, "op");

        BottlingOptimizer.Plan plan = production.suggestBottling(wine.getId(), new BigDecimal("75"));

        assertThat(plan.filledMl()).isEqualTo(41_250);
    }

    @Test
    void bottlingMovesStockFromBulkWineAndEmptyBottlesToBottledWine() {
        production.produce(wine.getId(), 1, "op");

        production.bottle(wine.getId(), Map.of(bottle750.getId(), 40, bottle375.getId(), 4), "op");

        assertThat(wine.getBulkLiters()).isEqualByComparingTo("43.5");
        assertThat(bottle750.getQuantity()).isEqualTo(10);
        assertThat(bottle375.getQuantity()).isEqualTo(6);
        assertThat(production.listBottledStock())
                .filteredOn(s -> s.getWineType().equals(wine))
                .extracting(s -> s.getBottleType().getVolumeMl(), s -> s.getQuantity())
                .containsExactly(org.assertj.core.groups.Tuple.tuple(750, 40),
                        org.assertj.core.groups.Tuple.tuple(375, 4));
    }

    @Test
    void bottlingMoreWineThanProducedIsRejected() {
        production.produce(wine.getId(), 1, "op");
        warehouse.addBottleStock(bottle750.getId(), 100, "keeper");

        assertThatThrownBy(() -> production.bottle(wine.getId(), Map.of(bottle750.getId(), 101), "op"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void bottlingMoreBottlesThanInStockIsRejected() {
        production.produce(wine.getId(), 1, "op");

        assertThatThrownBy(() -> production.bottle(wine.getId(), Map.of(bottle375.getId(), 11), "op"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("375");
    }

    private BottleType bottle(int volumeMl) {
        return warehouse.listBottles().stream().filter(b -> b.getVolumeMl() == volumeMl).findFirst().orElseThrow();
    }
}
