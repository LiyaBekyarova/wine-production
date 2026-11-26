package com.winery.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.winery.entity.ItemType;
import com.winery.entity.StockMovement;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @Query("""
            select m from StockMovement m
            left join fetch m.grapeVariety
            left join fetch m.bottleType
            left join fetch m.wineType
            where m.itemType = :type and m.createdAt < :before
            order by m.createdAt, m.id
            """)
    List<StockMovement> findByTypeBefore(@Param("type") ItemType type, @Param("before") LocalDateTime before);
}
