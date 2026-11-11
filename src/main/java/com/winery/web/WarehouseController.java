package com.winery.web;

import java.math.BigDecimal;
import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.winery.model.GrapeCategory;
import com.winery.service.BusinessException;
import com.winery.service.WarehouseService;

@Controller
@RequestMapping("/warehouse")
public class WarehouseController {

    private static final String REDIRECT = "redirect:/warehouse";

    private final WarehouseService warehouse;

    public WarehouseController(WarehouseService warehouse) {
        this.warehouse = warehouse;
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("grapes", warehouse.listGrapes());
        model.addAttribute("bottles", warehouse.listBottles());
        model.addAttribute("categories", GrapeCategory.values());
        return "warehouse";
    }

    @PostMapping("/grapes")
    public String registerGrape(@RequestParam String name, @RequestParam GrapeCategory category,
            @RequestParam BigDecimal yieldLitersPerKg, @RequestParam BigDecimal criticalMinimumKg,
            @RequestParam BigDecimal initialKg, Principal principal, RedirectAttributes flash) {
        return run(flash, "Сортът е регистриран.", () -> warehouse.registerGrape(name, category,
                yieldLitersPerKg, criticalMinimumKg, initialKg, principal.getName()));
    }

    @PostMapping("/grapes/{id}/stock")
    public String addGrapeStock(@PathVariable Long id, @RequestParam BigDecimal kg, Principal principal,
            RedirectAttributes flash) {
        return run(flash, "Количеството е заприходено.", () -> warehouse.addGrapeStock(id, kg, principal.getName()));
    }

    @PostMapping("/grapes/{id}/settings")
    public String updateGrapeSettings(@PathVariable Long id, @RequestParam BigDecimal yieldLitersPerKg,
            @RequestParam BigDecimal criticalMinimumKg, Principal principal, RedirectAttributes flash) {
        return run(flash, "Настройките са записани.", () -> warehouse.updateGrapeSettings(id, yieldLitersPerKg,
                criticalMinimumKg, principal.getName()));
    }

    @PostMapping("/bottles/{id}/stock")
    public String addBottleStock(@PathVariable Long id, @RequestParam int quantity, Principal principal,
            RedirectAttributes flash) {
        return run(flash, "Бутилките са заприходени.",
                () -> warehouse.addBottleStock(id, quantity, principal.getName()));
    }

    @PostMapping("/bottles/{id}/minimum")
    public String updateBottleMinimum(@PathVariable Long id, @RequestParam int criticalMinimum, Principal principal,
            RedirectAttributes flash) {
        return run(flash, "Критичният минимум е записан.",
                () -> warehouse.updateBottleMinimum(id, criticalMinimum, principal.getName()));
    }

    private static String run(RedirectAttributes flash, String success, Runnable action) {
        try {
            action.run();
            flash.addFlashAttribute("success", success);
        } catch (BusinessException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT;
    }
}
