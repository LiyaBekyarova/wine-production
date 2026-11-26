package com.winery.dto;

import java.math.BigDecimal;

import com.winery.entity.GrapeCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GrapeVarietyRequestDto {

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    private String name;

    @NotNull(message = "Category is required")
    private GrapeCategory category;

    @NotNull(message = "Wine yield is required")
    @Positive(message = "Wine yield must be positive")
    private BigDecimal wineYieldLitersPerKg;

    @NotNull(message = "Critical minimum is required")
    @PositiveOrZero(message = "Critical minimum must not be negative")
    private BigDecimal criticalMinimumKg;

    @NotNull(message = "Quantity is required")
    @PositiveOrZero(message = "Quantity must not be negative")
    private BigDecimal quantityKg;
}
