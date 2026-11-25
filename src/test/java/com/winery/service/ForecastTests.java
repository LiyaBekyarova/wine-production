package com.winery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.GrapeCategory;
import com.winery.model.GrapeVariety;
import com.winery.model.MovementReason;
import com.winery.model.StockMovement;
import com.winery.repository.StockMovementRepository;
import com.winery.service.ForecastService.Forecast;

@SpringBootTest
@Transactional
class ForecastTests {

    @Autowired
    private WarehouseService warehouse;

    @Autowired
    private ForecastService forecasts;

    @Autowired
    private StockMovementRepository movements;

    @Test
    void regressionRecoversAnExactLine() {
        LinearRegression line = LinearRegression.fit(new double[] {0, 1, 2, 3}, new double[] {10, 8, 6, 4});

        assertThat(line.slope()).isCloseTo(-2, within(1e-9));
        assertThat(line.intercept()).isCloseTo(10, within(1e-9));
        assertThat(line.solveFor(0)).isCloseTo(5, within(1e-9));
    }

    @Test
    void regressionNeedsPointsAtDifferentTimes() {
        assertThatThrownBy(() -> LinearRegression.fit(new double[] {1, 1}, new double[] {3, 4}))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void steadyConsumptionPredictsDateOfReachingMinimum() {
        GrapeVariety g = grape("Тест Прогноза", "200");
        move(g, "1000", 40);
        move(g, "-100", 30);
        move(g, "-100", 20);
        move(g, "-100", 10);
        move(g, "-100", 0);

        Forecast f = forecastFor("Тест Прогноза");

        assertThat(f.quantity()).isEqualByComparingTo("600");
        assertThat(f.dailyChange().doubleValue()).isCloseTo(-10, within(0.1));
        assertThat(f.daysLeft()).isBetween(39L, 41L);
        assertThat(f.expectedDate()).isEqualTo(LocalDate.now().plusDays(f.daysLeft()));
    }

    @Test
    void noForecastForGrowingStockOrTooFewMovements() {
        GrapeVariety growing = grape("Тест Растящ", "10");
        move(growing, "100", 30);
        move(growing, "100", 20);
        move(growing, "100", 10);
        GrapeVariety sparse = grape("Тест Малко", "10");
        move(sparse, "500", 20);
        move(sparse, "-100", 10);

        assertThat(forecasts.depletionForecasts()).extracting(Forecast::item)
                .doesNotContain("Тест Растящ", "Тест Малко");
    }

    private GrapeVariety grape(String name, String minimumKg) {
        return warehouse.registerGrape(name, GrapeCategory.WHITE, BigDecimal.ONE, new BigDecimal(minimumKg),
                BigDecimal.ZERO, "k");
    }

    private void move(GrapeVariety g, String kg, int daysAgo) {
        movements.save(StockMovement.grape(g, new BigDecimal(kg), MovementReason.INTAKE, "k",
                LocalDateTime.now().minusDays(daysAgo).minusMinutes(1)));
    }

    private Forecast forecastFor(String item) {
        List<Forecast> all = forecasts.depletionForecasts();
        return all.stream().filter(f -> f.item().equals(item)).findFirst().orElseThrow();
    }
}
