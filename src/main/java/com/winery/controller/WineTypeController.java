package com.winery.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.winery.dto.WineTypeRequestDto;
import com.winery.dto.WineTypeResponseDto;
import com.winery.service.WineService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/wines")
public class WineTypeController {

    private final WineService wineService;

    public WineTypeController(WineService wineService) {
        this.wineService = wineService;
    }

    @GetMapping
    public ResponseEntity<List<WineTypeResponseDto>> getAllWineTypes() {
        return ResponseEntity.ok(wineService.getAllWineTypes());
    }

    @GetMapping("/{id}")
    public ResponseEntity<WineTypeResponseDto> getWineTypeById(@PathVariable Long id) {
        return ResponseEntity.ok(wineService.getWineTypeById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<WineTypeResponseDto> createWineType(@Valid @RequestBody WineTypeRequestDto requestDto,
            Authentication authentication) {
        WineTypeResponseDto responseDto = wineService.createWineType(requestDto, authentication.getName());
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }
}
