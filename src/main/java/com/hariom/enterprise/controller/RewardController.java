package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.ApiResponse;
import com.hariom.enterprise.dto.RewardProgressDto;
import com.hariom.enterprise.dto.RewardProgressSummaryDto;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.RewardCatalogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rewards")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class RewardController {

    @Autowired
    private RewardCatalogService rewardService;

    @GetMapping
    public ResponseEntity<List<RewardProgressDto>> getMyRewards(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(rewardService.getUserRewards(user.getId()));
    }

    @GetMapping("/{rewardId}")
    public ResponseEntity<RewardProgressDto> getMyReward(@PathVariable Long rewardId,
                                                         @AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(rewardService.getUserReward(user.getId(), rewardId));
    }

    @GetMapping("/summary")
    public ResponseEntity<RewardProgressSummaryDto> getMyRewardSummary(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(rewardService.getUserRewardProgressSummary(user.getId()));
    }

    @PostMapping("/{rewardId}/claim")
    public ResponseEntity<ApiResponse> claimReward(@PathVariable Long rewardId,
                                                   @AuthenticationPrincipal UserDetailsImpl user) {
        rewardService.markRewardClaimed(user.getId(), rewardId);
        return ResponseEntity.ok(new ApiResponse(true, "Reward claimed successfully."));
    }
}
