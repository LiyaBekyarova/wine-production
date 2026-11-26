package com.winery.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.winery.entity.ItemType;
import com.winery.validation.ValidPeriod;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@ValidPeriod
public class ReportFilterDto {

    @NotNull(message = "Report type is required")
    private ItemType type;

    @NotNull(message = "Start date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @NotNull(message = "End date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;
}
