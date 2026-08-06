package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RetailerSummaryDto {
    private Long id;
    private String name;
    private String shopName;
    private String companyName;
    private String mobileNumber;
    private String email;
    private String city;
    private String gstNumber;
    private String tier;
    private Integer rewardPoints;
    private Long totalOrders;
    private BigDecimal totalPurchaseAmount;
    private String lastOrderDate;
    private Boolean isActive;
    private String onlineStatus;
    private String profileImageUrl;
    private String registrationDate;
}
