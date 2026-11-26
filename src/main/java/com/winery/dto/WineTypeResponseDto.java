package com.winery.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WineTypeResponseDto {

    private Long id;
    private String name;
    private BigDecimal bulkLiters;
    private BigDecimal litersPerBatch;
    private List<RecipeItemResponseDto> recipe;
}
