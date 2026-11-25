package com.winery.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.ItemType;
import com.winery.model.StockMovement;
import com.winery.repository.StockMovementRepository;

@Service
public class ForecastService {

    static final int WINDOW_DAYS = 60;
    static final int MIN_POINTS = 3;

    public record Forecast(String item, String unit, BigDecimal quantity, BigDecimal minimum,
            BigDecimal dailyChange, LocalDate expectedDate, long daysLeft) {
    }

    private final StockMovementRepository movements;

    public ForecastService(StockMovementRepository movements) {
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public List<Forecast> depletionForecasts() {
        LocalDateTime now = LocalDateTime.now();
        List<Forecast> forecasts = new ArrayList<>();
        for (ItemType type : List.of(ItemType.GRAPE, ItemType.BOTTLE)) {
            Map<String, List<StockMovement>> byItem = new LinkedHashMap<>();
            for (StockMovement m : movements.findByTypeBefore(type, now)) {
                byItem.computeIfAbsent(m.getItemName(), k -> new ArrayList<>()).add(m);
            }
            byItem.forEach((item, history) -> {
                Forecast forecast = forecast(item, type.getUnit(), history, now);
                if (forecast != null) {
                    forecasts.add(forecast);
                }
            });
        }
        forecasts.sort(Comparator.comparingLong(Forecast::daysLeft));
        return forecasts;
    }

    private static Forecast forecast(String item, String unit, List<StockMovement> history, LocalDateTime now) {
        LocalDateTime windowStart = now.minusDays(WINDOW_DAYS);
        List<double[]> points = new ArrayList<>();
        double balance = 0;
        for (StockMovement m : history) {
            balance += m.getQuantity().doubleValue();
            if (!m.getCreatedAt().isBefore(windowStart)) {
                points.add(new double[] {days(windowStart, m.getCreatedAt()), balance});
            }
        }
        double minimum = minimum(history.get(0));
        if (points.size() < MIN_POINTS || balance <= minimum) {
            return null;
        }
        double[] x = points.stream().mapToDouble(p -> p[0]).toArray();
        double[] y = points.stream().mapToDouble(p -> p[1]).toArray();
        LinearRegression trend;
        try {
            trend = LinearRegression.fit(x, y);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (trend.slope() >= 0) {
            return null;
        }
        long daysLeft = Math.max(0, (long) Math.ceil((minimum - balance) / trend.slope()));
        return new Forecast(item, unit, decimal(balance), decimal(minimum), decimal(trend.slope()),
                now.toLocalDate().plusDays(daysLeft), daysLeft);
    }

    private static double minimum(StockMovement m) {
        return m.getItemType() == ItemType.GRAPE
                ? m.getGrapeVariety().getCriticalMinimumKg().doubleValue()
                : m.getBottleType().getCriticalMinimum();
    }

    private static double days(LocalDateTime from, LocalDateTime to) {
        return Duration.between(from, to).toMinutes() / (60.0 * 24);
    }

    private static BigDecimal decimal(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
