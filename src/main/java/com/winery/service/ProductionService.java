package com.winery.service;

import java.util.List;

import com.winery.dto.BottledWineStockResponseDto;
import com.winery.dto.BottlingPlanDto;
import com.winery.dto.BottlingRequestDto;
import com.winery.dto.BottlingSuggestionRequestDto;
import com.winery.dto.ProductionRequestDto;
import com.winery.dto.ProductionResponseDto;

public interface ProductionService {

    ProductionResponseDto produce(ProductionRequestDto requestDto, String username);

    BottlingPlanDto suggestBottling(BottlingSuggestionRequestDto requestDto);

    List<BottledWineStockResponseDto> bottle(BottlingRequestDto requestDto, String username);

    List<BottledWineStockResponseDto> getBottledWineStock();
}
