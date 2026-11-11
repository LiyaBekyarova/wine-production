package com.winery.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.GrapeVariety;
import com.winery.model.WineRecipeItem;
import com.winery.model.WineType;
import com.winery.repository.GrapeVarietyRepository;
import com.winery.repository.WineTypeRepository;

@Service
public class WineService {

    private static final Logger log = LogManager.getLogger(WineService.class);

    private final WineTypeRepository wines;
    private final GrapeVarietyRepository grapes;

    public WineService(WineTypeRepository wines, GrapeVarietyRepository grapes) {
        this.wines = wines;
        this.grapes = grapes;
    }

    @Transactional(readOnly = true)
    public List<WineType> list() {
        return wines.findAll(Sort.by("name"));
    }

    @Transactional
    public WineType create(String name, Map<Long, BigDecimal> kgByGrapeVarietyId, String username) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            throw new BusinessException("Въведете име на виното.");
        }
        if (wines.existsByNameIgnoreCase(trimmed)) {
            throw new BusinessException("Вече има вино с това име.");
        }
        if (kgByGrapeVarietyId.isEmpty()) {
            throw new BusinessException("Рецептата трябва да съдържа поне един сорт грозде.");
        }
        WineType wine = new WineType(trimmed);
        kgByGrapeVarietyId.forEach((varietyId, kg) -> {
            if (kg == null || kg.signum() <= 0) {
                throw new BusinessException("Количествата в рецептата трябва да са положителни числа.");
            }
            GrapeVariety variety = grapes.findById(varietyId)
                    .orElseThrow(() -> new BusinessException("Няма такъв сорт грозде."));
            wine.addRecipeItem(new WineRecipeItem(wine, variety, kg));
        });
        wines.save(wine);
        log.info("Създаден тип вино '{}' с {} сорта в рецептата от {}", trimmed, wine.getRecipe().size(), username);
        return wine;
    }
}
