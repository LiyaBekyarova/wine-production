package com.winery.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bottle_types")
@Getter
@Setter
@NoArgsConstructor
public class BottleType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private int volumeMl;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private int criticalMinimum;

    public BottleType(int volumeMl) {
        this.volumeMl = volumeMl;
    }
}
