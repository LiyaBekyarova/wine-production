package com.winery.controller;

import java.util.List;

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

import com.winery.dto.BottleMinimumDto;
import com.winery.dto.BottleStockDto;
import com.winery.dto.BottleTypeResponseDto;
import com.winery.service.WarehouseService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bottles")
public class BottleTypeController {

    private final WarehouseService warehouseService;

    public BottleTypeController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping
    public ResponseEntity<List<BottleTypeResponseDto>> getAllBottleTypes() {
        return ResponseEntity.ok(warehouseService.getAllBottleTypes());
    }

    @PostMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_KEEPER')")
    public ResponseEntity<BottleTypeResponseDto> addBottleStock(@PathVariable Long id,
            @Valid @RequestBody BottleStockDto stockDto, Authentication authentication) {
        return ResponseEntity.ok(warehouseService.addBottleStock(id, stockDto, authentication.getName()));
    }

    @PutMapping("/{id}/minimum")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_KEEPER')")
    public ResponseEntity<BottleTypeResponseDto> updateBottleMinimum(@PathVariable Long id,
            @Valid @RequestBody BottleMinimumDto minimumDto, Authentication authentication) {
        return ResponseEntity.ok(warehouseService.updateBottleMinimum(id, minimumDto, authentication.getName()));
    }
}
