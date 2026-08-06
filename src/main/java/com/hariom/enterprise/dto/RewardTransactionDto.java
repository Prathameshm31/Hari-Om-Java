package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RewardTransactionDto {
    private Long id;
    private String date;
    private String type;
    private Integer pointsEarned;
    private Integer pointsRedeemed;
    private Integer balance;
    private String remarks;
    private String createdBy;
}
