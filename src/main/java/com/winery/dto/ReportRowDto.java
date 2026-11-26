package com.winery.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReportRowDto {

    private String item;
    private BigDecimal opening;
    private BigDecimal received;
    private BigDecimal consumed;
    private BigDecimal closing;
}
