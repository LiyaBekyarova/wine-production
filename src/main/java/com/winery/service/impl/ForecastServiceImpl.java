package com.winery.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.dto.ForecastDto;
import com.winery.entity.ItemType;
import com.winery.entity.StockMovement;
import com.winery.repository.StockMovementRepository;
import com.winery.service.ForecastService;
import com.winery.util.LinearRegression;

@Service
@Transactional(readOnly = true)
public class ForecastServiceImpl implements ForecastService {

    private static final int WINDOW_DAYS = 60;
    private static final int MIN_POINTS = 3;
    private static final double MINUTES_PER_DAY = 60.0 * 24;

    private final StockMovementRepository stockMovementRepository;

    public ForecastServiceImpl(StockMovementRepository stockMovementRepository) {
        this.stockMovementRepository = stockMovementRepository;
    }

    @Override
    public List<ForecastDto> getForecasts() {
        LocalDateTime now = LocalDateTime.now();
        List<ForecastDto> forecasts = new ArrayList<>();
        for (ItemType itemType : List.of(ItemType.GRAPE, ItemType.BOTTLE)) {
            Map<String, List<StockMovement>> movementsByItem = new LinkedHashMap<>();
            for (StockMovement movement : stockMovementRepository.findByTypeBefore(itemType, now)) {
                movementsByItem.computeIfAbsent(movement.getItemName(), item -> new ArrayList<>()).add(movement);
            }
            for (Map.Entry<String, List<StockMovement>> entry : movementsByItem.entrySet()) {
                ForecastDto forecast = forecast(itemType, entry.getKey(), entry.getValue(), now);
                if (forecast != null) {
                    forecasts.add(forecast);
                }
            }
        }
        forecasts.sort(Comparator.comparingLong(ForecastDto::getDaysLeft));
        return forecasts;
    }

    private ForecastDto forecast(ItemType itemType, String item, List<StockMovement> movements, LocalDateTime now) {
        LocalDateTime windowStart = now.minusDays(WINDOW_DAYS);
        List<Double> days = new ArrayList<>();
        List<Double> balances = new ArrayList<>();
        double balance = 0;
        for (StockMovement movement : movements) {
            balance += movement.getQuantity().doubleValue();
            if (!movement.getCreatedAt().isBefore(windowStart)) {
                days.add(Duration.between(windowStart, movement.getCreatedAt()).toMinutes() / MINUTES_PER_DAY);
                balances.add(balance);
            }
        }
        double minimum = criticalMinimum(movements.get(0));
        if (days.size() < MIN_POINTS || balance <= minimum) {
            return null;
        }

        LinearRegression trend;
        try {
            trend = LinearRegression.fit(toArray(days), toArray(balances));
        } catch (IllegalArgumentException exception) {
            return null;
        }
        if (trend.getSlope() >= 0) {
            return null;
        }

        long daysLeft = Math.max(0, (long) Math.ceil((minimum - balance) / trend.getSlope()));
        return new ForecastDto(itemType, item, toDecimal(balance), toDecimal(minimum),
                toDecimal(trend.getSlope()), now.toLocalDate().plusDays(daysLeft), daysLeft);
    }

    private double criticalMinimum(StockMovement movement) {
        if (movement.getItemType() == ItemType.GRAPE) {
            return movement.getGrapeVariety().getCriticalMinimumKg().doubleValue();
        }
        return movement.getBottleType().getCriticalMinimum();
    }

    private double[] toArray(List<Double> values) {
        double[] array = new double[values.size()];
        for (int i = 0; i < values.size(); i++) {
            array[i] = values.get(i);
        }
        return array;
    }

    private BigDecimal toDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
