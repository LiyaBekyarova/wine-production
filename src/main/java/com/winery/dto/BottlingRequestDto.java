package com.winery.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BottlingRequestDto {

    @NotNull(message = "Wine type is required")
    private Long wineTypeId;

    @NotEmpty(message = "At least one bottle type is required")
    @Valid
    private List<BottleCountDto> bottles;
}
