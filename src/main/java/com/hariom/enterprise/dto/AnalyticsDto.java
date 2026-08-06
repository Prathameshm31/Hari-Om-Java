package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AnalyticsDto {
    private List<MonthValueDto> monthlyPurchase;
    private List<MonthValueDto> monthlyRewardPoints;
    private List<MonthValueDto> monthlyOrders;
    private List<NameValueDto> categoryDistribution;
    private List<NameValueDto> brandPurchases;
    private List<FrequentProductDto> frequentProducts;
}
