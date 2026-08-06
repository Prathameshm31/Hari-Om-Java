package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RetailerDetailDto {
    private Long id;
    private String name;
    private String shopName;
    private String companyName;
    private String mobileNumber;
    private String email;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String gstNumber;
    private String panNumber;
    private String profileImageUrl;
    private String registrationDate;
    private Boolean isActive;
    private String onlineStatus;
    private String lastLoginTime;
    private String lastLogoutTime;
    private String tier;
    private Long totalOrders;
    private BigDecimal totalPurchaseAmount;
    private String lastOrderDate;
    private RewardInfoDto rewardInfo;
}
