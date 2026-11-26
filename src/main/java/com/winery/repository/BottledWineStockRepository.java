package com.winery.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.winery.entity.BottleType;
import com.winery.entity.BottledWineStock;
import com.winery.entity.WineType;

public interface BottledWineStockRepository extends JpaRepository<BottledWineStock, Long> {

    Optional<BottledWineStock> findByWineTypeAndBottleType(WineType wineType, BottleType bottleType);

    @Query("""
            select s from BottledWineStock s join fetch s.wineType w join fetch s.bottleType b
            order by w.name, b.volumeMl desc
            """)
    List<BottledWineStock> findAllWithDetails();
}
