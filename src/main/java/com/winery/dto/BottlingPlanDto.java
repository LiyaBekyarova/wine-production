package com.winery.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BottlingPlanDto {

    private Long wineTypeId;
    private long filledMl;
    private long leftoverMl;
    private List<BottleCountDto> bottles;
}
