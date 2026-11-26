package com.winery.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.winery.dto.ReportFilterDto;
import com.winery.dto.ReportRowDto;
import com.winery.service.ReportService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public ResponseEntity<List<ReportRowDto>> getStockReport(@Valid @ModelAttribute ReportFilterDto filterDto) {
        return ResponseEntity.ok(reportService.getStockReport(filterDto));
    }
}
