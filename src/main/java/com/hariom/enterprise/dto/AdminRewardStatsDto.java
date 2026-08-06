package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AdminRewardStatsDto {
    private long totalRewards;
    private long activeRewards;
    private long claimedRewards;
    private long rewardsPending;
    private String mostPopularReward;
    private List<RewardDto> recentlyAddedRewards;
}
