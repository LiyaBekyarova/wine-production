package com.winery.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.dto.BottleCountDto;
import com.winery.dto.BottledWineStockResponseDto;
import com.winery.dto.BottlingPlanDto;
import com.winery.dto.BottlingRequestDto;
import com.winery.dto.BottlingSuggestionRequestDto;
import com.winery.dto.ProductionRequestDto;
import com.winery.dto.ProductionResponseDto;
import com.winery.entity.BottleType;
import com.winery.entity.BottledWineStock;
import com.winery.entity.GrapeVariety;
import com.winery.entity.MovementReason;
import com.winery.entity.WineRecipeItem;
import com.winery.entity.WineType;
import com.winery.exception.ResourceNotFoundException;
import com.winery.exception.WineryApiException;
import com.winery.repository.BottleTypeRepository;
import com.winery.repository.BottledWineStockRepository;
import com.winery.repository.StockMovementRepository;
import com.winery.repository.WineTypeRepository;
import com.winery.service.ProductionService;
import com.winery.util.BottlingOptimizer;
import com.winery.util.BottlingPlan;

import lombok.extern.log4j.Log4j2;

@Service
@Transactional
@Log4j2
public class ProductionServiceImpl implements ProductionService {

    private static final BigDecimal ML_PER_LITER = BigDecimal.valueOf(1000);

    private final WineTypeRepository wineTypeRepository;
    private final BottleTypeRepository bottleTypeRepository;
    private final BottledWineStockRepository bottledWineStockRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ModelMapper modelMapper;

    public ProductionServiceImpl(WineTypeRepository wineTypeRepository, BottleTypeRepository bottleTypeRepository,
            BottledWineStockRepository bottledWineStockRepository,
            StockMovementRepository stockMovementRepository, ModelMapper modelMapper) {
        this.wineTypeRepository = wineTypeRepository;
        this.bottleTypeRepository = bottleTypeRepository;
        this.bottledWineStockRepository = bottledWineStockRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.modelMapper = modelMapper;
    }

    @Override
    public ProductionResponseDto produce(ProductionRequestDto requestDto, String username) {
        WineType wineType = findWineType(requestDto.getWineTypeId());
        BigDecimal batches = BigDecimal.valueOf(requestDto.getBatches());

        for (WineRecipeItem item : wineType.getRecipe()) {
            BigDecimal neededKg = item.getQuantityKg().multiply(batches);
            GrapeVariety grapeVariety = item.getGrapeVariety();
            if (grapeVariety.getQuantityKg().compareTo(neededKg) < 0) {
                throw new WineryApiException("Недостатъчно грозде от сорт " + grapeVariety.getName()
                        + ": нужни са " + neededKg.toPlainString() + " кг, налични са "
                        + grapeVariety.getQuantityKg().toPlainString() + " кг.");
            }
        }

        for (WineRecipeItem item : wineType.getRecipe()) {
            BigDecimal neededKg = item.getQuantityKg().multiply(batches);
            GrapeVariety grapeVariety = item.getGrapeVariety();
            grapeVariety.setQuantityKg(grapeVariety.getQuantityKg().subtract(neededKg));
            stockMovementRepository.save(StockMovementFactory.grape(grapeVariety, neededKg.negate(),
                    MovementReason.PRODUCTION, username));
        }

        BigDecimal litersProduced = wineType.getLitersPerBatch().multiply(batches).setScale(2, RoundingMode.DOWN);
        wineType.setBulkLiters(wineType.getBulkLiters().add(litersProduced));
        log.info("{} l of '{}' produced in {} batches by {}", litersProduced, wineType.getName(),
                requestDto.getBatches(), username);
        return new ProductionResponseDto(wineType.getId(), wineType.getName(), requestDto.getBatches(),
                litersProduced, wineType.getBulkLiters());
    }

    @Override
    @Transactional(readOnly = true)
    public BottlingPlanDto suggestBottling(BottlingSuggestionRequestDto requestDto) {
        WineType wineType = findWineType(requestDto.getWineTypeId());
        BigDecimal liters = requestDto.getLiters();
        if (liters.compareTo(wineType.getBulkLiters()) > 0) {
            throw new WineryApiException("Налични са само " + wineType.getBulkLiters().toPlainString()
                    + " л небутилирано вино от " + wineType.getName() + ".");
        }
        long volumeMl = liters.multiply(ML_PER_LITER).setScale(0, RoundingMode.DOWN).longValueExact();
        if (volumeMl > BottlingOptimizer.MAX_VOLUME_ML) {
            throw new WineryApiException("Наведнъж могат да се бутилират най-много "
                    + BottlingOptimizer.MAX_VOLUME_ML / 1000 + " л.");
        }

        List<BottleType> bottleTypes = bottleTypeRepository.findAll(Sort.by(Sort.Direction.DESC, "volumeMl"));
        Map<Integer, Integer> availableByVolumeMl = new LinkedHashMap<>();
        for (BottleType bottleType : bottleTypes) {
            availableByVolumeMl.put(bottleType.getVolumeMl(), bottleType.getQuantity());
        }
        BottlingPlan plan = BottlingOptimizer.optimize(volumeMl, availableByVolumeMl);

        List<BottleCountDto> bottles = new ArrayList<>();
        for (BottleType bottleType : bottleTypes) {
            bottles.add(new BottleCountDto(bottleType.getId(), bottleType.getVolumeMl(),
                    plan.getBottlesByVolumeMl().get(bottleType.getVolumeMl())));
        }
        return new BottlingPlanDto(wineType.getId(), plan.getFilledMl(), volumeMl - plan.getFilledMl(), bottles);
    }

    @Override
    public List<BottledWineStockResponseDto> bottle(BottlingRequestDto requestDto, String username) {
        WineType wineType = findWineType(requestDto.getWineTypeId());
        Map<BottleType, Integer> plan = new LinkedHashMap<>();
        long totalMl = 0;
        for (BottleCountDto bottleCountDto : requestDto.getBottles()) {
            int count = bottleCountDto.getCount();
            if (count == 0) {
                continue;
            }
            BottleType bottleType = bottleTypeRepository.findById(bottleCountDto.getBottleTypeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bottle type",
                            bottleCountDto.getBottleTypeId()));
            int requested = plan.getOrDefault(bottleType, 0) + count;
            if (requested > bottleType.getQuantity()) {
                throw new WineryApiException("Недостатъчно бутилки от " + bottleType.getVolumeMl()
                        + " ml: нужни са " + requested + ", налични са " + bottleType.getQuantity() + ".");
            }
            plan.put(bottleType, requested);
            totalMl += (long) count * bottleType.getVolumeMl();
        }
        if (plan.isEmpty()) {
            throw new WineryApiException("Изберете поне една бутилка за пълнене.");
        }
        BigDecimal liters = BigDecimal.valueOf(totalMl).divide(ML_PER_LITER);
        if (liters.compareTo(wineType.getBulkLiters()) > 0) {
            throw new WineryApiException("За тези бутилки са нужни " + liters.toPlainString()
                    + " л, а небутилираното вино е " + wineType.getBulkLiters().toPlainString() + " л.");
        }

        for (Map.Entry<BottleType, Integer> entry : plan.entrySet()) {
            BottleType bottleType = entry.getKey();
            int count = entry.getValue();
            bottleType.setQuantity(bottleType.getQuantity() - count);
            stockMovementRepository.save(StockMovementFactory.bottle(bottleType, -count,
                    MovementReason.BOTTLING, username));

            BottledWineStock stock = bottledWineStockRepository.findByWineTypeAndBottleType(wineType, bottleType)
                    .orElseGet(() -> {
                        BottledWineStock newStock = new BottledWineStock();
                        newStock.setWineType(wineType);
                        newStock.setBottleType(bottleType);
                        return bottledWineStockRepository.save(newStock);
                    });
            stock.setQuantity(stock.getQuantity() + count);
            stockMovementRepository.save(StockMovementFactory.bottledWine(wineType, bottleType, count, username));
        }
        wineType.setBulkLiters(wineType.getBulkLiters().subtract(liters));
        log.info("{} l of '{}' bottled by {}", liters, wineType.getName(), username);
        return getBottledWineStock();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BottledWineStockResponseDto> getBottledWineStock() {
        return bottledWineStockRepository.findAllWithDetails()
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    private BottledWineStockResponseDto toResponseDto(BottledWineStock stock) {
        BottledWineStockResponseDto responseDto = modelMapper.map(stock, BottledWineStockResponseDto.class);
        responseDto.setWineTypeId(stock.getWineType().getId());
        responseDto.setWineTypeName(stock.getWineType().getName());
        responseDto.setBottleTypeVolumeMl(stock.getBottleType().getVolumeMl());
        return responseDto;
    }

    private WineType findWineType(Long id) {
        return wineTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Wine type", id));
    }
}
