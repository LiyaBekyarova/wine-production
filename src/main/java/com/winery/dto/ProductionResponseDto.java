package com.winery.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductionResponseDto {

    private Long wineTypeId;
    private String wineTypeName;
    private int batches;
    private BigDecimal litersProduced;
    private BigDecimal bulkLiters;
}
