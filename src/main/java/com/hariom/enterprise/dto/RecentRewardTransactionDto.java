package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RecentRewardTransactionDto {
    private Long id;
    private Long retailerId;
    private String retailerName;
    private String type;
    private Integer pointsEarned;
    private Integer pointsRedeemed;
    private Integer balance;
    private String reason;
    private String createdBy;
    private String date;
}
