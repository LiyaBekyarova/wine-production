package com.winery.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProductionRequestDto {

    @NotNull(message = "Wine type is required")
    private Long wineTypeId;

    @NotNull(message = "Batches are required")
    @Positive(message = "Batches must be positive")
    private Integer batches;
}
