package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tier_history")
public class TierHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "retailer_id", nullable = false)
    private Retailer retailer;

    @Enumerated(EnumType.STRING)
    private Tier previousTier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tier newTier;

    @Column(length = 1000)
    private String reason;

    @Column(precision = 18, scale = 2)
    private BigDecimal totalPurchaseValue;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime upgradeDate;
}
