package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.RewardCatalogService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/rewards")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRewardController {

    @Autowired
    private RewardCatalogService rewardService;

    @GetMapping
    public ResponseEntity<PageResponse<RewardDto>> getAllRewards(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(rewardService.getAllRewards(search, status, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RewardDto> getReward(@PathVariable Long id) {
        return ResponseEntity.ok(rewardService.getReward(id));
    }

    @PostMapping
    public ResponseEntity<RewardDto> createReward(@Valid @RequestBody RewardRequest request,
                                                  @AuthenticationPrincipal UserDetailsImpl admin) {
        RewardDto created = rewardService.createReward(request,
                admin != null ? admin.getUsername() : "ADMIN");
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RewardDto> updateReward(@PathVariable Long id,
                                                  @Valid @RequestBody RewardRequest request) {
        return ResponseEntity.ok(rewardService.updateReward(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteReward(@PathVariable Long id) {
        rewardService.deleteReward(id);
        return ResponseEntity.ok(new ApiResponse(true, "Reward deleted successfully."));
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<RewardDto> toggleStatus(@PathVariable Long id) {
        return ResponseEntity.ok(rewardService.toggleRewardStatus(id));
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminRewardStatsDto> getStats() {
        return ResponseEntity.ok(rewardService.getAdminStats());
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(rewardService.uploadImage(file));
    }
}
