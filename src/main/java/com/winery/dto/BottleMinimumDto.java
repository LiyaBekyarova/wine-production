package com.winery.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BottleMinimumDto {

    @NotNull(message = "Critical minimum is required")
    @PositiveOrZero(message = "Critical minimum must not be negative")
    private Integer criticalMinimum;
}
