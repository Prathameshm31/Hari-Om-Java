package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_reward_progress")
public class UserRewardProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reward_id", nullable = false)
    private Reward reward;

    @Builder.Default
    @Column(nullable = false)
    private Integer currentPoints = 0;

    @Column(nullable = false)
    private Integer requiredPoints;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private RewardClaimStatus status = RewardClaimStatus.LOCKED;

    private LocalDateTime eligibleDate;

    private LocalDateTime claimedDate;
}
