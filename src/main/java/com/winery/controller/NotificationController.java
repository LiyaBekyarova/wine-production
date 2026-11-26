package com.winery.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.winery.dto.AlertDto;
import com.winery.dto.ForecastDto;
import com.winery.service.ForecastService;
import com.winery.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final ForecastService forecastService;

    public NotificationController(NotificationService notificationService, ForecastService forecastService) {
        this.notificationService = notificationService;
        this.forecastService = forecastService;
    }

    @GetMapping
    public ResponseEntity<List<AlertDto>> getAlerts() {
        return ResponseEntity.ok(notificationService.getAlerts());
    }

    @GetMapping("/forecasts")
    public ResponseEntity<List<ForecastDto>> getForecasts() {
        return ResponseEntity.ok(forecastService.getForecasts());
    }
}
