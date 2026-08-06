package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class TierHistoryDto {
    private Long id;
    private String previousTier;
    private String newTier;
    private String upgradeDate;
    private String reason;
    private BigDecimal totalPurchaseValue;
}
