package com.winery.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.dto.ReportFilterDto;
import com.winery.dto.ReportRowDto;
import com.winery.entity.StockMovement;
import com.winery.repository.StockMovementRepository;
import com.winery.service.ReportService;

@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final StockMovementRepository stockMovementRepository;

    public ReportServiceImpl(StockMovementRepository stockMovementRepository) {
        this.stockMovementRepository = stockMovementRepository;
    }

    @Override
    public List<ReportRowDto> getStockReport(ReportFilterDto filterDto) {
        LocalDateTime start = filterDto.getFrom().atStartOfDay();
        LocalDateTime end = filterDto.getTo().plusDays(1).atStartOfDay();

        Map<String, ReportRowDto> rows = new TreeMap<>();
        for (StockMovement movement : stockMovementRepository.findByTypeBefore(filterDto.getType(), end)) {
            String item = movement.getItemName();
            ReportRowDto row = rows.get(item);
            if (row == null) {
                row = new ReportRowDto(item, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
                rows.put(item, row);
            }
            BigDecimal quantity = movement.getQuantity();
            if (movement.getCreatedAt().isBefore(start)) {
                row.setOpening(row.getOpening().add(quantity));
            } else if (quantity.signum() >= 0) {
                row.setReceived(row.getReceived().add(quantity));
            } else {
                row.setConsumed(row.getConsumed().add(quantity.negate()));
            }
        }
        for (ReportRowDto row : rows.values()) {
            row.setClosing(row.getOpening().add(row.getReceived()).subtract(row.getConsumed()));
        }
        return new ArrayList<>(rows.values());
    }
}
