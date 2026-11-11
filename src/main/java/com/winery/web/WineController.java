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

import com.winery.service.BusinessException;
import com.winery.service.WarehouseService;
import com.winery.service.WineService;

@Controller
@RequestMapping("/wines")
public class WineController {

    private static final String KG_PREFIX = "kg_";

    private final WineService wines;
    private final WarehouseService warehouse;

    public WineController(WineService wines, WarehouseService warehouse) {
        this.wines = wines;
        this.warehouse = warehouse;
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("wines", wines.list());
        model.addAttribute("grapes", warehouse.listGrapes());
        return "wines";
    }

    @PostMapping
    public String create(@RequestParam String name, @RequestParam Map<String, String> params, Principal principal,
            RedirectAttributes flash) {
        try {
            wines.create(name, parseRecipe(params), principal.getName());
            flash.addFlashAttribute("success", "Виното е създадено.");
        } catch (BusinessException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/wines";
    }

    private static Map<Long, BigDecimal> parseRecipe(Map<String, String> params) {
        Map<Long, BigDecimal> recipe = new LinkedHashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith(KG_PREFIX) && !value.isBlank()) {
                try {
                    recipe.put(Long.valueOf(key.substring(KG_PREFIX.length())), new BigDecimal(value.trim()));
                } catch (NumberFormatException e) {
                    throw new BusinessException("Невалидно количество в рецептата.");
                }
            }
        });
        return recipe;
    }
}
