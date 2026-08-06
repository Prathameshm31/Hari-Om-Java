package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface RewardCatalogService {

    RewardDto createReward(RewardRequest request, String createdBy);

    RewardDto updateReward(Long id, RewardRequest request);

    RewardDto getReward(Long id);

    void deleteReward(Long id);

    RewardDto toggleRewardStatus(Long id);

    PageResponse<RewardDto> getAllRewards(String search, String status, int page, int size);

    AdminRewardStatsDto getAdminStats();

    UploadResponse uploadImage(MultipartFile file);

    List<RewardProgressDto> getUserRewards(Long userId);

    RewardProgressDto getUserReward(Long userId, Long rewardId);

    RewardProgressSummaryDto getUserRewardProgressSummary(Long userId);

    void markRewardClaimed(Long userId, Long rewardId);
}
