package com.winery.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "grape_varieties")
@Getter
@Setter
@NoArgsConstructor
public class GrapeVariety {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private GrapeCategory category;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantityKg = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 3)
    private BigDecimal wineYieldLitersPerKg;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal criticalMinimumKg = BigDecimal.ZERO;
}
