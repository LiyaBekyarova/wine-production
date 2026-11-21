package com.winery.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.BottleType;
import com.winery.model.GrapeVariety;
import com.winery.repository.BottleTypeRepository;
import com.winery.repository.GrapeVarietyRepository;

@Service
public class NotificationService {

    public enum Level {
        OUT_OF_STOCK("Липса"),
        CRITICAL_MINIMUM("Критичен минимум");

        private final String label;

        Level(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record Alert(Level level, String item, BigDecimal quantity, BigDecimal minimum, String unit) {
    }

    private final GrapeVarietyRepository grapes;
    private final BottleTypeRepository bottles;

    public NotificationService(GrapeVarietyRepository grapes, BottleTypeRepository bottles) {
        this.grapes = grapes;
        this.bottles = bottles;
    }

    @Transactional(readOnly = true)
    public List<Alert> currentAlerts() {
        List<Alert> alerts = new ArrayList<>();
        for (GrapeVariety g : grapes.findAll()) {
            add(alerts, "Грозде " + g.getName(), g.getQuantityKg(), g.getCriticalMinimumKg(), "кг");
        }
        for (BottleType b : bottles.findAll()) {
            add(alerts, "Бутилки " + b.getVolumeMl() + " ml", BigDecimal.valueOf(b.getQuantity()),
                    BigDecimal.valueOf(b.getCriticalMinimum()), "бр.");
        }
        alerts.sort(java.util.Comparator.comparing(Alert::level).thenComparing(Alert::item));
        return alerts;
    }

    private static void add(List<Alert> alerts, String item, BigDecimal quantity, BigDecimal minimum, String unit) {
        if (quantity.signum() <= 0) {
            alerts.add(new Alert(Level.OUT_OF_STOCK, item, quantity, minimum, unit));
        } else if (quantity.compareTo(minimum) <= 0) {
            alerts.add(new Alert(Level.CRITICAL_MINIMUM, item, quantity, minimum, unit));
        }
    }
}
