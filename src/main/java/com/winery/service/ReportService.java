package com.winery.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.ItemType;
import com.winery.model.StockMovement;
import com.winery.repository.StockMovementRepository;

@Service
public class ReportService {

    public record Row(String item, BigDecimal opening, BigDecimal received, BigDecimal consumed,
            BigDecimal closing) {
    }

    private final StockMovementRepository movements;

    public ReportService(StockMovementRepository movements) {
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public List<Row> stockReport(ItemType type, LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new BusinessException("Началната дата трябва да е преди крайната.");
        }
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        Map<String, BigDecimal[]> totals = new TreeMap<>();
        for (StockMovement m : movements.findByTypeBefore(type, end)) {
            BigDecimal[] t = totals.computeIfAbsent(m.getItemName(),
                    k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            BigDecimal quantity = m.getQuantity();
            if (m.getCreatedAt().isBefore(start)) {
                t[0] = t[0].add(quantity);
            } else if (quantity.signum() >= 0) {
                t[1] = t[1].add(quantity);
            } else {
                t[2] = t[2].add(quantity.negate());
            }
        }

        List<Row> rows = new ArrayList<>();
        totals.forEach((item, t) -> rows.add(new Row(item, t[0], t[1], t[2], t[0].add(t[1]).subtract(t[2]))));
        return rows;
    }
}
