package com.winery.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.BottleType;
import com.winery.model.BottledWineStock;
import com.winery.model.GrapeVariety;
import com.winery.model.MovementReason;
import com.winery.model.StockMovement;
import com.winery.model.WineRecipeItem;
import com.winery.model.WineType;
import com.winery.repository.BottleTypeRepository;
import com.winery.repository.BottledWineStockRepository;
import com.winery.repository.StockMovementRepository;
import com.winery.repository.WineTypeRepository;

@Service
public class ProductionService {

    private static final Logger log = LogManager.getLogger(ProductionService.class);
    private static final BigDecimal ML_PER_LITER = BigDecimal.valueOf(1000);

    private final WineTypeRepository wines;
    private final BottleTypeRepository bottles;
    private final BottledWineStockRepository bottledStock;
    private final StockMovementRepository movements;

    public ProductionService(WineTypeRepository wines, BottleTypeRepository bottles,
            BottledWineStockRepository bottledStock, StockMovementRepository movements) {
        this.wines = wines;
        this.bottles = bottles;
        this.bottledStock = bottledStock;
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public List<BottledWineStock> listBottledStock() {
        return bottledStock.findAllWithDetails();
    }

    @Transactional
    public BigDecimal produce(Long wineTypeId, int batches, String username) {
        if (batches <= 0) {
            throw new BusinessException("Броят партиди трябва да е положително число.");
        }
        WineType wine = wine(wineTypeId);
        BigDecimal factor = BigDecimal.valueOf(batches);

        for (WineRecipeItem item : wine.getRecipe()) {
            BigDecimal needed = item.getQuantityKg().multiply(factor);
            GrapeVariety variety = item.getGrapeVariety();
            if (variety.getQuantityKg().compareTo(needed) < 0) {
                throw new BusinessException("Недостатъчно грозде от сорт " + variety.getName() + ": нужни са "
                        + needed.toPlainString() + " кг, налични са " + variety.getQuantityKg().toPlainString()
                        + " кг.");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        for (WineRecipeItem item : wine.getRecipe()) {
            BigDecimal needed = item.getQuantityKg().multiply(factor);
            GrapeVariety variety = item.getGrapeVariety();
            variety.setQuantityKg(variety.getQuantityKg().subtract(needed));
            movements.save(StockMovement.grape(variety, needed.negate(), MovementReason.PRODUCTION, username, now));
        }
        BigDecimal liters = wine.getLitersPerBatch().multiply(factor).setScale(2, RoundingMode.DOWN);
        wine.setBulkLiters(wine.getBulkLiters().add(liters));
        log.info("Произведени {} л от '{}' ({} партиди) от {}", liters, wine.getName(), batches, username);
        return liters;
    }

    @Transactional(readOnly = true)
    public BottlingOptimizer.Plan suggestBottling(Long wineTypeId, BigDecimal liters) {
        WineType wine = wine(wineTypeId);
        if (liters == null || liters.signum() <= 0) {
            throw new BusinessException("Литрите трябва да са положително число.");
        }
        if (liters.compareTo(wine.getBulkLiters()) > 0) {
            throw new BusinessException("Налични са само " + wine.getBulkLiters().toPlainString()
                    + " л небутилирано вино от " + wine.getName() + ".");
        }
        long volumeMl = liters.multiply(ML_PER_LITER).setScale(0, RoundingMode.DOWN).longValueExact();
        if (volumeMl > BottlingOptimizer.MAX_VOLUME_ML) {
            throw new BusinessException("Наведнъж могат да се бутилират най-много "
                    + BottlingOptimizer.MAX_VOLUME_ML / 1000 + " л.");
        }
        Map<Integer, Integer> available = new LinkedHashMap<>();
        bottles.findAll().forEach(b -> available.put(b.getVolumeMl(), b.getQuantity()));
        return BottlingOptimizer.optimize(volumeMl, available);
    }

    @Transactional
    public void bottle(Long wineTypeId, Map<Long, Integer> countByBottleTypeId, String username) {
        WineType wine = wine(wineTypeId);
        Map<BottleType, Integer> plan = new LinkedHashMap<>();
        long totalMl = 0;
        for (Map.Entry<Long, Integer> entry : countByBottleTypeId.entrySet()) {
            int count = entry.getValue();
            if (count < 0) {
                throw new BusinessException("Броят бутилки не може да е отрицателен.");
            }
            if (count == 0) {
                continue;
            }
            BottleType bottle = bottles.findById(entry.getKey())
                    .orElseThrow(() -> new BusinessException("Няма такъв вид бутилка."));
            if (count > bottle.getQuantity()) {
                throw new BusinessException("Недостатъчно бутилки от " + bottle.getVolumeMl() + " ml: нужни са "
                        + count + ", налични са " + bottle.getQuantity() + ".");
            }
            plan.put(bottle, count);
            totalMl += (long) count * bottle.getVolumeMl();
        }
        if (plan.isEmpty()) {
            throw new BusinessException("Изберете поне една бутилка за пълнене.");
        }
        BigDecimal liters = BigDecimal.valueOf(totalMl).divide(ML_PER_LITER);
        if (liters.compareTo(wine.getBulkLiters()) > 0) {
            throw new BusinessException("За тези бутилки са нужни " + liters.toPlainString()
                    + " л, а небутилираното вино е " + wine.getBulkLiters().toPlainString() + " л.");
        }

        LocalDateTime now = LocalDateTime.now();
        plan.forEach((bottle, count) -> {
            bottle.setQuantity(bottle.getQuantity() - count);
            movements.save(StockMovement.bottle(bottle, -count, MovementReason.BOTTLING, username, now));
            BottledWineStock stock = bottledStock.findByWineTypeAndBottleType(wine, bottle)
                    .orElseGet(() -> bottledStock.save(new BottledWineStock(wine, bottle)));
            stock.setQuantity(stock.getQuantity() + count);
            movements.save(StockMovement.bottledWine(wine, bottle, count, username, now));
        });
        wine.setBulkLiters(wine.getBulkLiters().subtract(liters));
        log.info("Бутилирани {} л от '{}' от {}", liters, wine.getName(), username);
    }

    private WineType wine(Long id) {
        return wines.findById(id).orElseThrow(() -> new BusinessException("Няма такова вино."));
    }
}
