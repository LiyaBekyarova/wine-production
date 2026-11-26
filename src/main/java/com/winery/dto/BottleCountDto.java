package com.winery.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BottleCountDto {

    @NotNull(message = "Bottle type is required")
    private Long bottleTypeId;

    private Integer volumeMl;

    @NotNull(message = "Count is required")
    @PositiveOrZero(message = "Count must not be negative")
    private Integer count;
}
