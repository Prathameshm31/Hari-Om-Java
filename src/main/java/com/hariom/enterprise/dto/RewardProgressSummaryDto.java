package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RewardProgressSummaryDto {
    private Integer currentPoints;
    private RewardProgressDto nextReward;
}
