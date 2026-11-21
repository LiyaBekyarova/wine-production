package com.winery.web;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.winery.model.ItemType;
import com.winery.service.BusinessException;
import com.winery.service.ReportService;

@Controller
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/reports")
    public String report(@RequestParam(defaultValue = "GRAPE") ItemType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(30);
        model.addAttribute("types", ItemType.values());
        model.addAttribute("type", type);
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        try {
            model.addAttribute("rows", reports.stockReport(type, start, end));
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "reports";
    }
}
