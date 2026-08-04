package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class DashboardSummaryDto {
    private long totalProducts;
    private long totalOrders;
    private long totalCustomers;
    private BigDecimal totalSales;
}
