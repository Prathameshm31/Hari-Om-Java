package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RewardInfoDto {
    private Integer currentBalance;
    private Integer lifetimeEarned;
    private Integer pointsRedeemed;
    private Integer availablePoints;
    private String currentTier;
    private String nextTier;
    private BigDecimal purchaseForNextTier;
    private BigDecimal remainingPurchaseForNextTier;
    private Integer tierProgressPercent;
}
