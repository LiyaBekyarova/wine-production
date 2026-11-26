package com.winery.service;

import java.util.List;

import com.winery.dto.ForecastDto;

public interface ForecastService {

    List<ForecastDto> getForecasts();
}
