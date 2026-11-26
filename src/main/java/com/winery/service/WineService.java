package com.winery.service;

import java.util.List;

import com.winery.dto.WineTypeRequestDto;
import com.winery.dto.WineTypeResponseDto;

public interface WineService {

    List<WineTypeResponseDto> getAllWineTypes();

    WineTypeResponseDto getWineTypeById(Long id);

    WineTypeResponseDto createWineType(WineTypeRequestDto requestDto, String username);
}
