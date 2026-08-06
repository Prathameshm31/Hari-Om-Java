package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "reward_points")
public class RewardPoints {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "retailer_id", nullable = false, unique = true)
    private Retailer retailer;

    @Builder.Default
    @Column(nullable = false)
    private Integer currentBalance = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer lifetimeEarned = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer pointsRedeemed = 0;

    @UpdateTimestamp
    private LocalDateTime updatedDate;
}
