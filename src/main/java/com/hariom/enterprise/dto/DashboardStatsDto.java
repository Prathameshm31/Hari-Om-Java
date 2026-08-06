package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class DashboardStatsDto {
    private long totalRetailers;
    private long activeRetailers;
    private long inactiveRetailers;
    private long retailersAddedThisMonth;
    private long totalRewardPoints;
    private long pendingOrders;
    private long totalOrders;
    private BigDecimal totalPurchase;
    private long totalProducts;
}
