package com.winery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.BottleType;
import com.winery.model.GrapeCategory;
import com.winery.model.GrapeVariety;
import com.winery.model.ItemType;
import com.winery.model.MovementReason;
import com.winery.model.StockMovement;
import com.winery.repository.StockMovementRepository;
import com.winery.service.NotificationService.Alert;
import com.winery.service.NotificationService.Level;

@SpringBootTest
@Transactional
class ReportAndNotificationTests {

    @Autowired
    private WarehouseService warehouse;

    @Autowired
    private ReportService reports;

    @Autowired
    private NotificationService notifications;

    @Autowired
    private StockMovementRepository movements;

    @Test
    void reportSplitsMovementsIntoOpeningBalanceAndPeriodTurnover() {
        GrapeVariety g = warehouse.registerGrape("Гъмза", GrapeCategory.RED, BigDecimal.ONE, BigDecimal.ZERO,
                BigDecimal.ZERO, "k");
        move(g, "1000", LocalDate.of(2026, 9, 1));
        move(g, "-300", LocalDate.of(2026, 9, 20));
        move(g, "200", LocalDate.of(2026, 10, 5));
        move(g, "-150", LocalDate.of(2026, 10, 31));
        move(g, "999", LocalDate.of(2026, 11, 1));

        ReportService.Row row = rowFor("Гъмза",
                reports.stockReport(ItemType.GRAPE, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)));

        assertThat(row.opening()).isEqualByComparingTo("700");
        assertThat(row.received()).isEqualByComparingTo("200");
        assertThat(row.consumed()).isEqualByComparingTo("150");
        assertThat(row.closing()).isEqualByComparingTo("750");
    }

    @Test
    void reportRejectsReversedPeriod() {
        assertThatThrownBy(() -> reports.stockReport(ItemType.BOTTLE, LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 1, 1))).isInstanceOf(BusinessException.class);
    }

    @Test
    void grapeAtOrBelowMinimumRaisesCriticalAlert() {
        warehouse.registerGrape("Рубин", GrapeCategory.RED, BigDecimal.ONE, new BigDecimal("100"),
                new BigDecimal("100"), "k");
        warehouse.registerGrape("Мискет", GrapeCategory.WHITE, BigDecimal.ONE, new BigDecimal("100"),
                new BigDecimal("100.01"), "k");

        List<Alert> alerts = notifications.currentAlerts();

        assertThat(alerts).filteredOn(a -> a.item().equals("Грозде Рубин"))
                .extracting(Alert::level).containsExactly(Level.CRITICAL_MINIMUM);
        assertThat(alerts).noneMatch(a -> a.item().equals("Грозде Мискет"));
    }

    @Test
    void emptyStockRaisesOutOfStockAlertUntilRefilled() {
        BottleType bottle = warehouse.listBottles().get(0);
        String item = "Бутилки " + bottle.getVolumeMl() + " ml";

        assertThat(notifications.currentAlerts()).filteredOn(a -> a.item().equals(item))
                .extracting(Alert::level).containsExactly(Level.OUT_OF_STOCK);

        warehouse.addBottleStock(bottle.getId(), 10, "k");

        assertThat(notifications.currentAlerts()).noneMatch(a -> a.item().equals(item));
    }

    private void move(GrapeVariety g, String kg, LocalDate day) {
        movements.save(StockMovement.grape(g, new BigDecimal(kg), MovementReason.INTAKE, "k",
                LocalDateTime.of(day.getYear(), day.getMonth(), day.getDayOfMonth(), 12, 0)));
    }

    private static ReportService.Row rowFor(String item, List<ReportService.Row> rows) {
        return rows.stream().filter(r -> r.item().equals(item)).findFirst().orElseThrow();
    }
}
