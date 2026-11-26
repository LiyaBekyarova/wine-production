package com.winery.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.winery.dto.BottledWineStockResponseDto;
import com.winery.dto.BottlingPlanDto;
import com.winery.dto.BottlingRequestDto;
import com.winery.dto.BottlingSuggestionRequestDto;
import com.winery.dto.ProductionRequestDto;
import com.winery.dto.ProductionResponseDto;
import com.winery.service.ProductionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/production")
public class ProductionController {

    private final ProductionService productionService;

    public ProductionController(ProductionService productionService) {
        this.productionService = productionService;
    }

    @PostMapping("/batches")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<ProductionResponseDto> produce(@Valid @RequestBody ProductionRequestDto requestDto,
            Authentication authentication) {
        ProductionResponseDto responseDto = productionService.produce(requestDto, authentication.getName());
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

    @PostMapping("/bottling/suggestion")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<BottlingPlanDto> suggestBottling(
            @Valid @RequestBody BottlingSuggestionRequestDto requestDto) {
        return ResponseEntity.ok(productionService.suggestBottling(requestDto));
    }

    @PostMapping("/bottling")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<List<BottledWineStockResponseDto>> bottle(
            @Valid @RequestBody BottlingRequestDto requestDto, Authentication authentication) {
        List<BottledWineStockResponseDto> stock = productionService.bottle(requestDto, authentication.getName());
        return new ResponseEntity<>(stock, HttpStatus.CREATED);
    }

    @GetMapping("/bottled-wines")
    public ResponseEntity<List<BottledWineStockResponseDto>> getBottledWineStock() {
        return ResponseEntity.ok(productionService.getBottledWineStock());
    }
}
