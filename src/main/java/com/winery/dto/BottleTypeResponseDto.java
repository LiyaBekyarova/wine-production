package com.winery.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BottleTypeResponseDto {

    private Long id;
    private int volumeMl;
    private int quantity;
    private int criticalMinimum;
}
