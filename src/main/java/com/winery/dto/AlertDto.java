package com.winery.dto;

import java.math.BigDecimal;

import com.winery.entity.ItemType;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AlertDto {

    public static final String OUT_OF_STOCK = "OUT_OF_STOCK";
    public static final String CRITICAL_MINIMUM = "CRITICAL_MINIMUM";

    private String level;
    private ItemType itemType;
    private String item;
    private BigDecimal quantity;
    private BigDecimal minimum;
}
