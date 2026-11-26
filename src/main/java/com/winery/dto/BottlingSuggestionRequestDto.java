package com.winery.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BottlingSuggestionRequestDto {

    @NotNull(message = "Wine type is required")
    private Long wineTypeId;

    @NotNull(message = "Liters are required")
    @Positive(message = "Liters must be positive")
    private BigDecimal liters;
}
