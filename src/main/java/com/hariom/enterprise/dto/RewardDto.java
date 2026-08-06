package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class RewardDto {
    private Long id;
    private String rewardName;
    private String description;
    private Integer requiredPoints;
    private BigDecimal rewardValue;
    private String category;
    private String imageUrl;
    private String terms;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private Boolean isDeleted;
    private String createdBy;
    private String createdDate;
    private String updatedDate;
}
