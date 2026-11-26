package com.winery.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.dto.RecipeItemRequestDto;
import com.winery.dto.RecipeItemResponseDto;
import com.winery.dto.WineTypeRequestDto;
import com.winery.dto.WineTypeResponseDto;
import com.winery.entity.GrapeVariety;
import com.winery.entity.WineRecipeItem;
import com.winery.entity.WineType;
import com.winery.exception.ResourceNotFoundException;
import com.winery.exception.WineryApiException;
import com.winery.repository.GrapeVarietyRepository;
import com.winery.repository.WineTypeRepository;
import com.winery.service.WineService;

import lombok.extern.log4j.Log4j2;

@Service
@Transactional
@Log4j2
public class WineServiceImpl implements WineService {

    private final WineTypeRepository wineTypeRepository;
    private final GrapeVarietyRepository grapeVarietyRepository;
    private final ModelMapper modelMapper;

    public WineServiceImpl(WineTypeRepository wineTypeRepository, GrapeVarietyRepository grapeVarietyRepository,
            ModelMapper modelMapper) {
        this.wineTypeRepository = wineTypeRepository;
        this.grapeVarietyRepository = grapeVarietyRepository;
        this.modelMapper = modelMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WineTypeResponseDto> getAllWineTypes() {
        return wineTypeRepository.findAll(Sort.by("name"))
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WineTypeResponseDto getWineTypeById(Long id) {
        WineType wineType = wineTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Wine type", id));
        return toResponseDto(wineType);
    }

    @Override
    public WineTypeResponseDto createWineType(WineTypeRequestDto requestDto, String username) {
        String name = requestDto.getName().trim();
        if (wineTypeRepository.existsByNameIgnoreCase(name)) {
            throw new WineryApiException("Вече има вино с това име.");
        }
        WineType wineType = new WineType();
        wineType.setName(name);

        Set<Long> usedGrapeVarietyIds = new HashSet<>();
        for (RecipeItemRequestDto itemDto : requestDto.getRecipe()) {
            if (!usedGrapeVarietyIds.add(itemDto.getGrapeVarietyId())) {
                throw new WineryApiException("Един сорт грозде може да участва в рецептата само веднъж.");
            }
            GrapeVariety grapeVariety = grapeVarietyRepository.findById(itemDto.getGrapeVarietyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Grape variety", itemDto.getGrapeVarietyId()));
            WineRecipeItem item = new WineRecipeItem();
            item.setWineType(wineType);
            item.setGrapeVariety(grapeVariety);
            item.setQuantityKg(itemDto.getQuantityKg());
            wineType.getRecipe().add(item);
        }

        WineType savedWineType = wineTypeRepository.save(wineType);
        log.info("Wine type '{}' created by {}", name, username);
        return toResponseDto(savedWineType);
    }

    private WineTypeResponseDto toResponseDto(WineType wineType) {
        WineTypeResponseDto responseDto = new WineTypeResponseDto();
        responseDto.setId(wineType.getId());
        responseDto.setName(wineType.getName());
        responseDto.setBulkLiters(wineType.getBulkLiters());
        responseDto.setLitersPerBatch(wineType.getLitersPerBatch());
        responseDto.setRecipe(wineType.getRecipe()
                .stream()
                .map(this::toRecipeItemDto)
                .toList());
        return responseDto;
    }

    private RecipeItemResponseDto toRecipeItemDto(WineRecipeItem item) {
        RecipeItemResponseDto itemDto = modelMapper.map(item, RecipeItemResponseDto.class);
        itemDto.setGrapeVarietyId(item.getGrapeVariety().getId());
        itemDto.setGrapeVarietyName(item.getGrapeVariety().getName());
        return itemDto;
    }
}
