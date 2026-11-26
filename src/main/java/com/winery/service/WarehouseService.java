package com.winery.service;

import java.util.List;

import com.winery.dto.BottleMinimumDto;
import com.winery.dto.BottleStockDto;
import com.winery.dto.BottleTypeResponseDto;
import com.winery.dto.GrapeStockDto;
import com.winery.dto.GrapeVarietyRequestDto;
import com.winery.dto.GrapeVarietyResponseDto;
import com.winery.dto.GrapeVarietyUpdateDto;

public interface WarehouseService {

    List<GrapeVarietyResponseDto> getAllGrapeVarieties();

    GrapeVarietyResponseDto getGrapeVarietyById(Long id);

    GrapeVarietyResponseDto createGrapeVariety(GrapeVarietyRequestDto requestDto, String username);

    GrapeVarietyResponseDto updateGrapeVariety(Long id, GrapeVarietyUpdateDto updateDto, String username);

    GrapeVarietyResponseDto addGrapeStock(Long id, GrapeStockDto stockDto, String username);

    List<BottleTypeResponseDto> getAllBottleTypes();

    BottleTypeResponseDto addBottleStock(Long id, BottleStockDto stockDto, String username);

    BottleTypeResponseDto updateBottleMinimum(Long id, BottleMinimumDto minimumDto, String username);
}
