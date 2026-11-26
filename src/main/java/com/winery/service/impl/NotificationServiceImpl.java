package com.winery.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.dto.AlertDto;
import com.winery.entity.BottleType;
import com.winery.entity.GrapeVariety;
import com.winery.entity.ItemType;
import com.winery.repository.BottleTypeRepository;
import com.winery.repository.GrapeVarietyRepository;
import com.winery.service.NotificationService;

@Service
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private final GrapeVarietyRepository grapeVarietyRepository;
    private final BottleTypeRepository bottleTypeRepository;

    public NotificationServiceImpl(GrapeVarietyRepository grapeVarietyRepository,
            BottleTypeRepository bottleTypeRepository) {
        this.grapeVarietyRepository = grapeVarietyRepository;
        this.bottleTypeRepository = bottleTypeRepository;
    }

    @Override
    public List<AlertDto> getAlerts() {
        List<AlertDto> alerts = new ArrayList<>();
        for (GrapeVariety grapeVariety : grapeVarietyRepository.findAll()) {
            addAlert(alerts, ItemType.GRAPE, grapeVariety.getName(), grapeVariety.getQuantityKg(),
                    grapeVariety.getCriticalMinimumKg());
        }
        for (BottleType bottleType : bottleTypeRepository.findAll()) {
            addAlert(alerts, ItemType.BOTTLE, bottleType.getVolumeMl() + " ml",
                    BigDecimal.valueOf(bottleType.getQuantity()),
                    BigDecimal.valueOf(bottleType.getCriticalMinimum()));
        }
        alerts.sort(Comparator.comparing(AlertDto::getLevel).reversed()
                .thenComparing(AlertDto::getItemType)
                .thenComparing(AlertDto::getItem));
        return alerts;
    }

    private void addAlert(List<AlertDto> alerts, ItemType itemType, String item, BigDecimal quantity,
            BigDecimal minimum) {
        if (quantity.signum() <= 0) {
            alerts.add(new AlertDto(AlertDto.OUT_OF_STOCK, itemType, item, quantity, minimum));
        } else if (quantity.compareTo(minimum) <= 0) {
            alerts.add(new AlertDto(AlertDto.CRITICAL_MINIMUM, itemType, item, quantity, minimum));
        }
    }
}
