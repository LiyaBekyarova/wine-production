package com.winery.web;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.winery.service.BottlingOptimizer;
import com.winery.service.BusinessException;
import com.winery.service.ProductionService;
import com.winery.service.WarehouseService;
import com.winery.service.WineService;

@Controller
@RequestMapping("/production")
public class ProductionController {

    private static final String COUNT_PREFIX = "count_";
    private static final String REDIRECT = "redirect:/production";

    private final ProductionService production;
    private final WineService wines;
    private final WarehouseService warehouse;

    public ProductionController(ProductionService production, WineService wines, WarehouseService warehouse) {
        this.production = production;
        this.wines = wines;
        this.warehouse = warehouse;
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("wines", wines.list());
        model.addAttribute("bottles", warehouse.listBottles());
        model.addAttribute("bottledStock", production.listBottledStock());
        return "production";
    }

    @PostMapping("/produce")
    public String produce(@RequestParam Long wineTypeId, @RequestParam int batches, Principal principal,
            RedirectAttributes flash) {
        try {
            BigDecimal liters = production.produce(wineTypeId, batches, principal.getName());
            flash.addFlashAttribute("success", "Произведени са " + liters.toPlainString() + " л.");
        } catch (BusinessException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT;
    }

    @PostMapping("/bottling/suggest")
    public String suggest(@RequestParam Long wineTypeId, @RequestParam BigDecimal liters, Model model,
            RedirectAttributes flash) {
        try {
            BottlingOptimizer.Plan plan = production.suggestBottling(wineTypeId, liters);
            model.addAttribute("plan", plan);
            model.addAttribute("planWineTypeId", wineTypeId);
            model.addAttribute("planLiters", liters);
            model.addAttribute("planLeftoverMl",
                    liters.multiply(BigDecimal.valueOf(1000)).longValue() - plan.filledMl());
            return page(model);
        } catch (BusinessException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return REDIRECT;
        }
    }

    @PostMapping("/bottling")
    public String bottle(@RequestParam Long wineTypeId, @RequestParam Map<String, String> params, Principal principal,
            RedirectAttributes flash) {
        try {
            production.bottle(wineTypeId, parseCounts(params), principal.getName());
            flash.addFlashAttribute("success", "Виното е бутилирано.");
        } catch (BusinessException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT;
    }

    private static Map<Long, Integer> parseCounts(Map<String, String> params) {
        Map<Long, Integer> counts = new LinkedHashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith(COUNT_PREFIX) && !value.isBlank()) {
                try {
                    counts.put(Long.valueOf(key.substring(COUNT_PREFIX.length())), Integer.valueOf(value.trim()));
                } catch (NumberFormatException e) {
                    throw new BusinessException("Невалиден брой бутилки.");
                }
            }
        });
        return counts;
    }
}
