package com.winery.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecipeItemResponseDto {

    private Long grapeVarietyId;
    private String grapeVarietyName;
    private BigDecimal quantityKg;
}
