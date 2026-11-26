package com.winery.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.winery.entity.GrapeVariety;

public interface GrapeVarietyRepository extends JpaRepository<GrapeVariety, Long> {

    boolean existsByNameIgnoreCase(String name);
}
