package com.hariom.enterprise.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RewardRequest {

    @NotBlank(message = "Reward name is required")
    private String rewardName;

    private String description;

    @NotNull(message = "Required points are required")
    @Min(value = 1, message = "Required points must be at least 1")
    private Integer requiredPoints;

    private BigDecimal rewardValue;

    private String category;

    private String imageUrl;

    private String terms;

    private LocalDate startDate;

    private LocalDate endDate;

    private String status;
}
