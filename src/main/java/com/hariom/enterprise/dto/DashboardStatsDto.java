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
    private long approvedToday;
    private long rejectedToday;
    private long processingOrders;
    private long deliveredOrders;
    private long totalOrders;
    private BigDecimal totalPurchase;
    private long totalProducts;
}
