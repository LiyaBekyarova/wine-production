package com.winery.web;

import java.security.Principal;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.winery.service.NotificationService;

@ControllerAdvice
public class GlobalModelAdvice {

    private final NotificationService notifications;

    public GlobalModelAdvice(NotificationService notifications) {
        this.notifications = notifications;
    }

    @ModelAttribute("alertCount")
    public int alertCount(Principal principal) {
        return principal == null ? 0 : notifications.currentAlerts().size();
    }
}
