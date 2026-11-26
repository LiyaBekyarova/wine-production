package com.winery.api;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.winery.entity.GrapeVariety;
import com.winery.entity.ItemType;
import com.winery.entity.MovementReason;
import com.winery.entity.StockMovement;
import com.winery.repository.GrapeVarietyRepository;
import com.winery.repository.StockMovementRepository;

class ReportAndNotificationApiTests extends ApiTestSupport {

    @Autowired
    private GrapeVarietyRepository grapeVarietyRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Test
    void reportSplitsMovementsIntoOpeningBalanceAndPeriodTurnover() throws Exception {
        GrapeVariety grape = grapeVarietyRepository.findById(createGrape("Отчет", "1", "0", "0")).orElseThrow();
        move(grape, "1000", LocalDate.of(2026, 9, 1).atTime(12, 0));
        move(grape, "-300", LocalDate.of(2026, 9, 20).atTime(12, 0));
        move(grape, "200", LocalDate.of(2026, 10, 5).atTime(12, 0));
        move(grape, "-150", LocalDate.of(2026, 10, 31).atTime(12, 0));
        move(grape, "999", LocalDate.of(2026, 11, 1).atTime(12, 0));

        String row = "$[?(@.item == 'Отчет')]";
        mvc.perform(get("/api/reports").param("type", "GRAPE").param("from", "2026-10-01")
                        .param("to", "2026-10-31").with(keeper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath(row + ".opening").value(700.0))
                .andExpect(jsonPath(row + ".received").value(200.0))
                .andExpect(jsonPath(row + ".consumed").value(150.0))
                .andExpect(jsonPath(row + ".closing").value(750.0));
    }

    @Test
    void reportRejectsReversedOrMissingPeriod() throws Exception {
        mvc.perform(get("/api/reports").param("type", "BOTTLE").param("from", "2026-02-01")
                        .param("to", "2026-01-01").with(operator()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
        mvc.perform(get("/api/reports").param("type", "BOTTLE").with(operator()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.from").exists())
                .andExpect(jsonPath("$.fieldErrors.to").exists());
    }

    @Test
    void alertsDistinguishOutOfStockFromCriticalMinimum() throws Exception {
        createGrape("Липсващ", "1", "100", "0");
        createGrape("Критичен", "1", "100", "100");
        createGrape("Достатъчен", "1", "100", "100.01");

        mvc.perform(get("/api/notifications").with(operator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.item == 'Липсващ')].level").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$[?(@.item == 'Критичен')].level").value("CRITICAL_MINIMUM"))
                .andExpect(jsonPath("$[*].item", not(hasItem("Достатъчен"))));
    }

    @Test
    void steadyConsumptionProducesForecast() throws Exception {
        GrapeVariety grape = grapeVarietyRepository.findById(createGrape("Прогноза", "1", "200", "0"))
                .orElseThrow();
        LocalDateTime now = LocalDateTime.now().minusMinutes(1);
        move(grape, "1000", now.minusDays(40));
        move(grape, "-100", now.minusDays(30));
        move(grape, "-100", now.minusDays(20));
        move(grape, "-100", now.minusDays(10));
        move(grape, "-100", now);

        GrapeVariety growing = grapeVarietyRepository.findById(createGrape("Растящ", "1", "10", "0"))
                .orElseThrow();
        move(growing, "100", now.minusDays(30));
        move(growing, "100", now.minusDays(20));
        move(growing, "100", now.minusDays(10));

        String row = "$[?(@.item == 'Прогноза')]";
        mvc.perform(get("/api/notifications/forecasts").with(keeper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath(row + ".quantity").value(600.0))
                .andExpect(jsonPath(row + ".minimum").value(200.0))
                .andExpect(jsonPath(row + ".dailyChange", hasItem(closeTo(-10.0, 0.1))))
                .andExpect(jsonPath(row + ".daysLeft", hasItem(40)))
                .andExpect(jsonPath("$[*].item", not(hasItem("Растящ"))));
    }

    private void move(GrapeVariety grape, String quantityKg, LocalDateTime createdAt) {
        StockMovement movement = new StockMovement();
        movement.setItemType(ItemType.GRAPE);
        movement.setReason(MovementReason.INTAKE);
        movement.setGrapeVariety(grape);
        movement.setQuantity(new BigDecimal(quantityKg).setScale(2));
        movement.setUsername("keeper");
        movement.setCreatedAt(createdAt);
        stockMovementRepository.save(movement);
    }
}
