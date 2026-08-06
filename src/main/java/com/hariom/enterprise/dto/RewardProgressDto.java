package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class RewardProgressDto {
    private Long rewardId;
    private String rewardName;
    private String description;
    private Integer requiredPoints;
    private BigDecimal rewardValue;
    private String category;
    private String imageUrl;
    private String terms;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private Integer currentPoints;
    private Integer remainingPoints;
    private Integer progressPercent;
    private LocalDateTime eligibleDate;
    private LocalDateTime claimedDate;
}
