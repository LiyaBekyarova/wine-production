package com.winery.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BottledWineStockResponseDto {

    private Long wineTypeId;
    private String wineTypeName;
    private int bottleTypeVolumeMl;
    private int quantity;
}
