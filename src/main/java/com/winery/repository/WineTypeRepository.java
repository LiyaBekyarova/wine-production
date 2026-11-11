package com.winery.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.winery.model.WineType;

public interface WineTypeRepository extends JpaRepository<WineType, Long> {

    boolean existsByNameIgnoreCase(String name);
}
