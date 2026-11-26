package com.winery.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.winery.entity.ItemType;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ForecastDto {

    private ItemType itemType;
    private String item;
    private BigDecimal quantity;
    private BigDecimal minimum;
    private BigDecimal dailyChange;
    private LocalDate expectedDate;
    private long daysLeft;
}
