package com.winery.service;

import java.util.List;

import com.winery.dto.AlertDto;

public interface NotificationService {

    List<AlertDto> getAlerts();
}
