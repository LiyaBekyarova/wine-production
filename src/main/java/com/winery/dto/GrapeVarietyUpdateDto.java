package com.winery.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GrapeVarietyUpdateDto {

    @NotNull(message = "Wine yield is required")
    @Positive(message = "Wine yield must be positive")
    private BigDecimal wineYieldLitersPerKg;

    @NotNull(message = "Critical minimum is required")
    @PositiveOrZero(message = "Critical minimum must not be negative")
    private BigDecimal criticalMinimumKg;
}
