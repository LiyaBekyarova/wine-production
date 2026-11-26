package com.winery.service;

import java.util.List;

import com.winery.dto.ReportFilterDto;
import com.winery.dto.ReportRowDto;

public interface ReportService {

    List<ReportRowDto> getStockReport(ReportFilterDto filterDto);
}
