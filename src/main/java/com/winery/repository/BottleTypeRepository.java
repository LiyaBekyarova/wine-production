package com.winery.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.winery.entity.BottleType;

public interface BottleTypeRepository extends JpaRepository<BottleType, Long> {

    boolean existsByVolumeMl(int volumeMl);
}
