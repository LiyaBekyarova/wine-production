package com.winery.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.dto.BottleMinimumDto;
import com.winery.dto.BottleStockDto;
import com.winery.dto.BottleTypeResponseDto;
import com.winery.dto.GrapeStockDto;
import com.winery.dto.GrapeVarietyRequestDto;
import com.winery.dto.GrapeVarietyResponseDto;
import com.winery.dto.GrapeVarietyUpdateDto;
import com.winery.entity.BottleType;
import com.winery.entity.GrapeVariety;
import com.winery.entity.MovementReason;
import com.winery.exception.ResourceNotFoundException;
import com.winery.exception.WineryApiException;
import com.winery.repository.BottleTypeRepository;
import com.winery.repository.GrapeVarietyRepository;
import com.winery.repository.StockMovementRepository;
import com.winery.service.WarehouseService;

import lombok.extern.log4j.Log4j2;

@Service
@Transactional
@Log4j2
public class WarehouseServiceImpl implements WarehouseService {

    private final GrapeVarietyRepository grapeVarietyRepository;
    private final BottleTypeRepository bottleTypeRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ModelMapper modelMapper;

    public WarehouseServiceImpl(GrapeVarietyRepository grapeVarietyRepository,
            BottleTypeRepository bottleTypeRepository, StockMovementRepository stockMovementRepository,
            ModelMapper modelMapper) {
        this.grapeVarietyRepository = grapeVarietyRepository;
        this.bottleTypeRepository = bottleTypeRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.modelMapper = modelMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GrapeVarietyResponseDto> getAllGrapeVarieties() {
        return grapeVarietyRepository.findAll(Sort.by("name"))
                .stream()
                .map(grapeVariety -> modelMapper.map(grapeVariety, GrapeVarietyResponseDto.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GrapeVarietyResponseDto getGrapeVarietyById(Long id) {
        return modelMapper.map(findGrapeVariety(id), GrapeVarietyResponseDto.class);
    }

    @Override
    public GrapeVarietyResponseDto createGrapeVariety(GrapeVarietyRequestDto requestDto, String username) {
        String name = requestDto.getName().trim();
        if (grapeVarietyRepository.existsByNameIgnoreCase(name)) {
            throw new WineryApiException("Вече има сорт с това име.");
        }
        GrapeVariety grapeVariety = modelMapper.map(requestDto, GrapeVariety.class);
        grapeVariety.setId(null);
        grapeVariety.setName(name);
        GrapeVariety savedGrapeVariety = grapeVarietyRepository.save(grapeVariety);

        if (savedGrapeVariety.getQuantityKg().signum() > 0) {
            stockMovementRepository.save(StockMovementFactory.grape(savedGrapeVariety,
                    savedGrapeVariety.getQuantityKg(), MovementReason.INTAKE, username));
        }
        log.info("Grape variety '{}' registered by {}", name, username);
        return modelMapper.map(savedGrapeVariety, GrapeVarietyResponseDto.class);
    }

    @Override
    public GrapeVarietyResponseDto updateGrapeVariety(Long id, GrapeVarietyUpdateDto updateDto, String username) {
        GrapeVariety grapeVariety = findGrapeVariety(id);
        grapeVariety.setWineYieldLitersPerKg(updateDto.getWineYieldLitersPerKg());
        grapeVariety.setCriticalMinimumKg(updateDto.getCriticalMinimumKg());
        log.info("Grape variety '{}' settings updated by {}", grapeVariety.getName(), username);
        return modelMapper.map(grapeVariety, GrapeVarietyResponseDto.class);
    }

    @Override
    public GrapeVarietyResponseDto addGrapeStock(Long id, GrapeStockDto stockDto, String username) {
        GrapeVariety grapeVariety = findGrapeVariety(id);
        grapeVariety.setQuantityKg(grapeVariety.getQuantityKg().add(stockDto.getQuantityKg()));
        stockMovementRepository.save(StockMovementFactory.grape(grapeVariety, stockDto.getQuantityKg(),
                MovementReason.INTAKE, username));
        log.info("{} kg of '{}' received by {}", stockDto.getQuantityKg(), grapeVariety.getName(), username);
        return modelMapper.map(grapeVariety, GrapeVarietyResponseDto.class);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BottleTypeResponseDto> getAllBottleTypes() {
        return bottleTypeRepository.findAll(Sort.by(Sort.Direction.DESC, "volumeMl"))
                .stream()
                .map(bottleType -> modelMapper.map(bottleType, BottleTypeResponseDto.class))
                .toList();
    }

    @Override
    public BottleTypeResponseDto addBottleStock(Long id, BottleStockDto stockDto, String username) {
        BottleType bottleType = findBottleType(id);
        bottleType.setQuantity(bottleType.getQuantity() + stockDto.getQuantity());
        stockMovementRepository.save(StockMovementFactory.bottle(bottleType, stockDto.getQuantity(),
                MovementReason.INTAKE, username));
        log.info("{} bottles of {} ml received by {}", stockDto.getQuantity(), bottleType.getVolumeMl(), username);
        return modelMapper.map(bottleType, BottleTypeResponseDto.class);
    }

    @Override
    public BottleTypeResponseDto updateBottleMinimum(Long id, BottleMinimumDto minimumDto, String username) {
        BottleType bottleType = findBottleType(id);
        bottleType.setCriticalMinimum(minimumDto.getCriticalMinimum());
        log.info("Critical minimum of {} ml bottles set to {} by {}", bottleType.getVolumeMl(),
                minimumDto.getCriticalMinimum(), username);
        return modelMapper.map(bottleType, BottleTypeResponseDto.class);
    }

    private GrapeVariety findGrapeVariety(Long id) {
        return grapeVarietyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grape variety", id));
    }

    private BottleType findBottleType(Long id) {
        return bottleTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bottle type", id));
    }
}
