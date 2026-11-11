package com.winery.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.BottleType;
import com.winery.model.GrapeCategory;
import com.winery.model.GrapeVariety;
import com.winery.model.MovementReason;
import com.winery.model.StockMovement;
import com.winery.repository.BottleTypeRepository;
import com.winery.repository.GrapeVarietyRepository;
import com.winery.repository.StockMovementRepository;

@Service
public class WarehouseService {

    public static final List<Integer> BOTTLE_VOLUMES_ML = List.of(750, 375, 200, 187);

    private static final Logger log = LogManager.getLogger(WarehouseService.class);

    private final GrapeVarietyRepository grapes;
    private final BottleTypeRepository bottles;
    private final StockMovementRepository movements;

    public WarehouseService(GrapeVarietyRepository grapes, BottleTypeRepository bottles,
            StockMovementRepository movements) {
        this.grapes = grapes;
        this.bottles = bottles;
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public List<GrapeVariety> listGrapes() {
        return grapes.findAll(Sort.by("name"));
    }

    @Transactional(readOnly = true)
    public List<BottleType> listBottles() {
        return bottles.findAll(Sort.by(Sort.Direction.DESC, "volumeMl"));
    }

    @Transactional
    public GrapeVariety registerGrape(String name, GrapeCategory category, BigDecimal yieldLitersPerKg,
            BigDecimal criticalMinimumKg, BigDecimal initialKg, String username) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            throw new BusinessException("Въведете име на сорта.");
        }
        if (grapes.existsByNameIgnoreCase(trimmed)) {
            throw new BusinessException("Вече има сорт с това име.");
        }
        requirePositive(yieldLitersPerKg, "Добивът трябва да е положително число.");
        requireNotNegative(criticalMinimumKg, "Критичният минимум не може да е отрицателен.");
        requireNotNegative(initialKg, "Количеството не може да е отрицателно.");

        GrapeVariety variety = new GrapeVariety(trimmed, category, yieldLitersPerKg);
        variety.setCriticalMinimumKg(criticalMinimumKg);
        grapes.save(variety);
        log.info("Регистриран сорт '{}' ({}) от {}", trimmed, category, username);
        if (initialKg.signum() > 0) {
            addGrapeStock(variety.getId(), initialKg, username);
        }
        return variety;
    }

    @Transactional
    public void addGrapeStock(Long id, BigDecimal kg, String username) {
        requirePositive(kg, "Количеството трябва да е положително число.");
        GrapeVariety variety = grape(id);
        variety.setQuantityKg(variety.getQuantityKg().add(kg));
        movements.save(StockMovement.grape(variety, kg, MovementReason.INTAKE, username, LocalDateTime.now()));
        log.info("Заприходени {} кг от сорт '{}' от {}", kg, variety.getName(), username);
    }

    @Transactional
    public void updateGrapeSettings(Long id, BigDecimal yieldLitersPerKg, BigDecimal criticalMinimumKg,
            String username) {
        requirePositive(yieldLitersPerKg, "Добивът трябва да е положително число.");
        requireNotNegative(criticalMinimumKg, "Критичният минимум не може да е отрицателен.");
        GrapeVariety variety = grape(id);
        variety.setWineYieldLitersPerKg(yieldLitersPerKg);
        variety.setCriticalMinimumKg(criticalMinimumKg);
        log.info("Променени настройки на сорт '{}': добив {} л/кг, минимум {} кг, от {}",
                variety.getName(), yieldLitersPerKg, criticalMinimumKg, username);
    }

    @Transactional
    public void addBottleStock(Long id, int quantity, String username) {
        if (quantity <= 0) {
            throw new BusinessException("Броят трябва да е положително число.");
        }
        BottleType bottle = bottle(id);
        bottle.setQuantity(bottle.getQuantity() + quantity);
        movements.save(StockMovement.bottle(bottle, quantity, MovementReason.INTAKE, username, LocalDateTime.now()));
        log.info("Заприходени {} бутилки от {} ml от {}", quantity, bottle.getVolumeMl(), username);
    }

    @Transactional
    public void updateBottleMinimum(Long id, int criticalMinimum, String username) {
        if (criticalMinimum < 0) {
            throw new BusinessException("Критичният минимум не може да е отрицателен.");
        }
        BottleType bottle = bottle(id);
        bottle.setCriticalMinimum(criticalMinimum);
        log.info("Критичен минимум за бутилки {} ml: {} бр., от {}", bottle.getVolumeMl(), criticalMinimum, username);
    }

    @Transactional
    public void ensureBottleTypesExist() {
        for (int volume : BOTTLE_VOLUMES_ML) {
            if (!bottles.existsByVolumeMl(volume)) {
                bottles.save(new BottleType(volume));
            }
        }
    }

    private GrapeVariety grape(Long id) {
        return grapes.findById(id).orElseThrow(() -> new BusinessException("Няма такъв сорт грозде."));
    }

    private BottleType bottle(Long id) {
        return bottles.findById(id).orElseThrow(() -> new BusinessException("Няма такъв вид бутилка."));
    }

    private static void requirePositive(BigDecimal value, String message) {
        if (value == null || value.signum() <= 0) {
            throw new BusinessException(message);
        }
    }

    private static void requireNotNegative(BigDecimal value, String message) {
        if (value == null || value.signum() < 0) {
            throw new BusinessException(message);
        }
    }
}
