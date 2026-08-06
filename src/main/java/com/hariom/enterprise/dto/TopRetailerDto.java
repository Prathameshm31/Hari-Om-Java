package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class TopRetailerDto {
    private int rank;
    private Long retailerId;
    private String retailerName;
    private String shopName;
    private String tier;
    private Integer rewardPoints;
    private BigDecimal totalPurchase;
    private Long totalOrders;
    private String lastOrderDate;
    private String profileImageUrl;
    private String city;
}
