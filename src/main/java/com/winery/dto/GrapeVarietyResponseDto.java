package com.winery.dto;

import java.math.BigDecimal;

import com.winery.entity.GrapeCategory;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GrapeVarietyResponseDto {

    private Long id;
    private String name;
    private GrapeCategory category;
    private BigDecimal quantityKg;
    private BigDecimal wineYieldLitersPerKg;
    private BigDecimal criticalMinimumKg;
}
