package com.winery.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.winery.dto.GrapeStockDto;
import com.winery.dto.GrapeVarietyRequestDto;
import com.winery.dto.GrapeVarietyResponseDto;
import com.winery.dto.GrapeVarietyUpdateDto;
import com.winery.service.WarehouseService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/grapes")
public class GrapeVarietyController {

    private final WarehouseService warehouseService;

    public GrapeVarietyController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping
    public ResponseEntity<List<GrapeVarietyResponseDto>> getAllGrapeVarieties() {
        return ResponseEntity.ok(warehouseService.getAllGrapeVarieties());
    }

    @GetMapping("/{id}")
    public ResponseEntity<GrapeVarietyResponseDto> getGrapeVarietyById(@PathVariable Long id) {
        return ResponseEntity.ok(warehouseService.getGrapeVarietyById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_KEEPER')")
    public ResponseEntity<GrapeVarietyResponseDto> createGrapeVariety(
            @Valid @RequestBody GrapeVarietyRequestDto requestDto, Authentication authentication) {
        GrapeVarietyResponseDto responseDto = warehouseService.createGrapeVariety(requestDto,
                authentication.getName());
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_KEEPER')")
    public ResponseEntity<GrapeVarietyResponseDto> updateGrapeVariety(@PathVariable Long id,
            @Valid @RequestBody GrapeVarietyUpdateDto updateDto, Authentication authentication) {
        return ResponseEntity.ok(warehouseService.updateGrapeVariety(id, updateDto, authentication.getName()));
    }

    @PostMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_KEEPER')")
    public ResponseEntity<GrapeVarietyResponseDto> addGrapeStock(@PathVariable Long id,
            @Valid @RequestBody GrapeStockDto stockDto, Authentication authentication) {
        return ResponseEntity.ok(warehouseService.addGrapeStock(id, stockDto, authentication.getName()));
    }
}
