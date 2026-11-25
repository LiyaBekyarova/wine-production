package com.winery.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.winery.service.ForecastService;
import com.winery.service.NotificationService;

@Controller
public class NotificationController {

    private final NotificationService notifications;
    private final ForecastService forecasts;

    public NotificationController(NotificationService notifications, ForecastService forecasts) {
        this.notifications = notifications;
        this.forecasts = forecasts;
    }

    @GetMapping("/notifications")
    public String page(Model model) {
        model.addAttribute("alerts", notifications.currentAlerts());
        model.addAttribute("forecasts", forecasts.depletionForecasts());
        return "notifications";
    }
}
