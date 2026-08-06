package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tier_master")
public class TierMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private Tier tierName;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal minPurchaseValue;

    private Integer rewardRate;

    private Integer bonusPoints;

    private Integer displayOrder;

    @Column(length = 1000)
    private String description;
}
