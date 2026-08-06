package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.repository.RetailerRepository;
import com.hariom.enterprise.repository.RewardPointsRepository;
import com.hariom.enterprise.repository.RewardRepository;
import com.hariom.enterprise.repository.UserRepository;
import com.hariom.enterprise.repository.UserRewardProgressRepository;
import com.hariom.enterprise.service.RewardCatalogService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RewardCatalogServiceImpl implements RewardCatalogService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    @Autowired
    private RewardRepository rewardRepository;

    @Autowired
    private UserRewardProgressRepository progressRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private RewardPointsRepository rewardPointsRepository;

    @Value("${app.upload.dir:${user.dir}/uploads}")
    private String uploadDir;

    // ---------------- Admin: CRUD ----------------

    @Override
    @Transactional
    public RewardDto createReward(RewardRequest request, String createdBy) {
        Reward reward = Reward.builder()
                .rewardName(request.getRewardName().trim())
                .description(request.getDescription())
                .requiredPoints(request.getRequiredPoints())
                .rewardValue(request.getRewardValue())
                .category(request.getCategory())
                .imageUrl(request.getImageUrl())
                .terms(request.getTerms())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .status(parseStatus(request.getStatus()))
                .isDeleted(false)
                .createdBy(createdBy != null ? createdBy : "ADMIN")
                .build();
        validateDates(reward);
        return toDto(rewardRepository.save(reward));
    }

    @Override
    @Transactional
    public RewardDto updateReward(Long id, RewardRequest request) {
        Reward reward = getActiveReward(id);
        reward.setRewardName(request.getRewardName().trim());
        reward.setDescription(request.getDescription());
        reward.setRequiredPoints(request.getRequiredPoints());
        reward.setRewardValue(request.getRewardValue());
        reward.setCategory(request.getCategory());
        if (request.getImageUrl() != null && !request.getImageUrl().isBlank()) {
            reward.setImageUrl(request.getImageUrl());
        }
        reward.setTerms(request.getTerms());
        reward.setStartDate(request.getStartDate());
        reward.setEndDate(request.getEndDate());
        reward.setStatus(parseStatus(request.getStatus()));
        validateDates(reward);
        return toDto(rewardRepository.save(reward));
    }

    @Override
    @Transactional(readOnly = true)
    public RewardDto getReward(Long id) {
        return toDto(getActiveReward(id));
    }

    @Override
    @Transactional
    public void deleteReward(Long id) {
        Reward reward = getActiveReward(id);
        reward.setIsDeleted(true);
        reward.setStatus(RewardStatus.INACTIVE);
        rewardRepository.save(reward);
    }

    @Override
    @Transactional
    public RewardDto toggleRewardStatus(Long id) {
        Reward reward = getActiveReward(id);
        reward.setStatus(reward.getStatus() == RewardStatus.ACTIVE ? RewardStatus.INACTIVE : RewardStatus.ACTIVE);
        return toDto(rewardRepository.save(reward));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RewardDto> getAllRewards(String search, String status, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Specification<Reward> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("isDeleted")));
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("rewardName")), like),
                        cb.like(cb.lower(root.get("category")), like)
                ));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Reward> result = rewardRepository.findAll(spec,
                PageRequest.of(page, safeSize, Sort.by(Sort.Direction.DESC, "createdDate")));
        return PageResponse.<RewardDto>builder()
                .content(result.getContent().stream().map(this::toDto).collect(Collectors.toList()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminRewardStatsDto getAdminStats() {
        List<Reward> all = rewardRepository.findByIsDeletedFalseOrderByCreatedDateDesc(PageRequest.of(0, 5));
        return AdminRewardStatsDto.builder()
                .totalRewards(rewardRepository.countByIsDeletedFalse())
                .activeRewards(rewardRepository.countByIsDeletedFalseAndStatus(RewardStatus.ACTIVE))
                .claimedRewards(progressRepository.countByStatus(RewardClaimStatus.CLAIMED))
                .rewardsPending(progressRepository.countByStatus(RewardClaimStatus.ELIGIBLE))
                .mostPopularReward(findMostPopularReward())
                .recentlyAddedRewards(all.stream().map(this::toDto).collect(Collectors.toList()))
                .build();
    }

    @Override
    @Transactional
    public UploadResponse uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("Please choose an image file to upload.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new CustomException("Image size must not exceed 5 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new CustomException("Only JPG, PNG and WEBP images are allowed.");
        }
        String extension = switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String filename = "reward-" + UUID.randomUUID() + extension;
        try {
            Path dir = Paths.get(uploadDir, "rewards").toAbsolutePath();
            Files.createDirectories(dir);
            Path target = dir.resolve(filename);
            file.transferTo(target);
            return UploadResponse.builder().path("/uploads/rewards/" + filename).build();
        } catch (IOException e) {
            throw new CustomException("Failed to save image: " + e.getMessage());
        }
    }

    // ---------------- User: catalog + progress ----------------

    @Override
    @Transactional
    public List<RewardProgressDto> getUserRewards(Long userId) {
        int currentPoints = getUserCurrentPoints(userId);
        User user = getUser(userId);
        List<Reward> rewards = rewardRepository.findAll().stream()
                .filter(r -> !Boolean.TRUE.equals(r.getIsDeleted()))
                .filter(r -> r.getStatus() == RewardStatus.ACTIVE)
                .filter(this::isWithinValidity)
                .sorted(Comparator.comparing(Reward::getRequiredPoints))
                .collect(Collectors.toList());
        return rewards.stream()
                .map(r -> buildProgress(user, r, currentPoints))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RewardProgressDto getUserReward(Long userId, Long rewardId) {
        Reward reward = rewardRepository.findByIdAndIsDeletedFalse(rewardId)
                .orElseThrow(() -> new ResourceNotFoundException("Reward not found with id: " + rewardId));
        if (reward.getStatus() != RewardStatus.ACTIVE || !isWithinValidity(reward)) {
            throw new ResourceNotFoundException("Reward is not currently active.");
        }
        int currentPoints = getUserCurrentPoints(userId);
        return buildProgress(getUser(userId), reward, currentPoints);
    }

    @Override
    @Transactional
    public RewardProgressSummaryDto getUserRewardProgressSummary(Long userId) {
        int currentPoints = getUserCurrentPoints(userId);
        User user = getUser(userId);
        Reward next = rewardRepository.findAll().stream()
                .filter(r -> !Boolean.TRUE.equals(r.getIsDeleted()))
                .filter(r -> r.getStatus() == RewardStatus.ACTIVE)
                .filter(this::isWithinValidity)
                .filter(r -> r.getRequiredPoints() > currentPoints)
                .min(Comparator.comparing(Reward::getRequiredPoints))
                .orElse(null);
        return RewardProgressSummaryDto.builder()
                .currentPoints(currentPoints)
                .nextReward(next != null ? buildProgress(user, next, currentPoints) : null)
                .build();
    }

    @Override
    @Transactional
    public void markRewardClaimed(Long userId, Long rewardId) {
        Reward reward = rewardRepository.findByIdAndIsDeletedFalse(rewardId)
                .orElseThrow(() -> new ResourceNotFoundException("Reward not found with id: " + rewardId));
        User user = getUser(userId);
        UserRewardProgress progress = progressRepository.findByUserIdAndRewardId(userId, rewardId)
                .orElseGet(() -> createProgress(user, reward, getUserCurrentPoints(userId)));
        progress.setCurrentPoints(getUserCurrentPoints(userId));
        if (progress.getCurrentPoints() < progress.getRequiredPoints()) {
            throw new CustomException("Reward cannot be claimed before reaching the required points. "
                    + "Required: " + progress.getRequiredPoints() + ", Current: " + progress.getCurrentPoints());
        }
        if (progress.getStatus() == RewardClaimStatus.LOCKED) {
            progress.setStatus(RewardClaimStatus.ELIGIBLE);
            progress.setEligibleDate(LocalDateTime.now());
        }
        progress.setStatus(RewardClaimStatus.CLAIMED);
        progress.setClaimedDate(LocalDateTime.now());
        progressRepository.save(progress);
    }

    // ---------------- Helpers ----------------

    private RewardProgressDto buildProgress(User user, Reward reward, int currentPoints) {
        UserRewardProgress progress = progressRepository.findByUserIdAndRewardId(user.getId(), reward.getId())
                .orElseGet(() -> createProgress(user, reward, currentPoints));
        int required = progress.getRequiredPoints() != null ? progress.getRequiredPoints() : reward.getRequiredPoints();
        boolean nowEligible = currentPoints >= required && progress.getStatus() == RewardClaimStatus.LOCKED;
        if (nowEligible || progress.getCurrentPoints() == null || !progress.getCurrentPoints().equals(currentPoints)) {
            progress.setCurrentPoints(currentPoints);
            progress.setRequiredPoints(required);
            if (nowEligible) {
                progress.setStatus(RewardClaimStatus.ELIGIBLE);
                progress.setEligibleDate(LocalDateTime.now());
            }
            progressRepository.save(progress);
        }
        int remaining = Math.max(0, required - currentPoints);
        int percent = required > 0 ? (int) Math.min(100, Math.floor((currentPoints * 100.0) / required)) : 0;
        return RewardProgressDto.builder()
                .rewardId(reward.getId())
                .rewardName(reward.getRewardName())
                .description(reward.getDescription())
                .requiredPoints(required)
                .rewardValue(reward.getRewardValue())
                .category(reward.getCategory())
                .imageUrl(reward.getImageUrl())
                .terms(reward.getTerms())
                .startDate(reward.getStartDate())
                .endDate(reward.getEndDate())
                .status(progress.getStatus().name())
                .currentPoints(currentPoints)
                .remainingPoints(remaining)
                .progressPercent(percent)
                .eligibleDate(progress.getEligibleDate())
                .claimedDate(progress.getClaimedDate())
                .build();
    }

    private UserRewardProgress createProgress(User user, Reward reward, int currentPoints) {
        return progressRepository.save(UserRewardProgress.builder()
                .user(user)
                .reward(reward)
                .currentPoints(currentPoints)
                .requiredPoints(reward.getRequiredPoints())
                .status(RewardClaimStatus.LOCKED)
                .build());
    }

    private int getUserCurrentPoints(Long userId) {
        return retailerRepository.findByUserId(userId)
                .flatMap(r -> rewardPointsRepository.findByRetailerId(r.getId()))
                .map(RewardPoints::getCurrentBalance)
                .orElse(0);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    private Reward getActiveReward(Long id) {
        return rewardRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reward not found with id: " + id));
    }

    private boolean isWithinValidity(Reward reward) {
        LocalDate today = LocalDate.now();
        if (reward.getStartDate() != null && reward.getStartDate().isAfter(today)) return false;
        if (reward.getEndDate() != null && reward.getEndDate().isBefore(today)) return false;
        return true;
    }

    private void validateDates(Reward reward) {
        if (reward.getStartDate() != null && reward.getEndDate() != null
                && reward.getEndDate().isBefore(reward.getStartDate())) {
            throw new CustomException("End date cannot be before start date.");
        }
    }

    private RewardStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return RewardStatus.ACTIVE;
        try {
            return RewardStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new CustomException("Invalid status. Allowed values: ACTIVE, INACTIVE");
        }
    }

    private String findMostPopularReward() {
        List<Object[]> rows = progressRepository.countByRewardGrouped(List.of(RewardClaimStatus.ELIGIBLE, RewardClaimStatus.CLAIMED));
        Object[] best = null;
        for (Object[] row : rows) {
            if (best == null || ((Number) row[1]).longValue() > ((Number) best[1]).longValue()) {
                best = row;
            }
        }
        if (best != null) {
            Long rewardId = ((Number) best[0]).longValue();
            return rewardRepository.findByIdAndIsDeletedFalse(rewardId)
                    .map(Reward::getRewardName)
                    .orElse(null);
        }
        return rewardRepository.findByIsDeletedFalseOrderByCreatedDateDesc(PageRequest.of(0, 1)).stream()
                .findFirst()
                .map(Reward::getRewardName)
                .orElse(null);
    }

    private RewardDto toDto(Reward r) {
        return RewardDto.builder()
                .id(r.getId())
                .rewardName(r.getRewardName())
                .description(r.getDescription())
                .requiredPoints(r.getRequiredPoints())
                .rewardValue(r.getRewardValue())
                .category(r.getCategory())
                .imageUrl(r.getImageUrl())
                .terms(r.getTerms())
                .startDate(r.getStartDate())
                .endDate(r.getEndDate())
                .status(r.getStatus() != null ? r.getStatus().name() : null)
                .isDeleted(r.getIsDeleted())
                .createdBy(r.getCreatedBy())
                .createdDate(r.getCreatedDate() != null ? r.getCreatedDate().toString() : null)
                .updatedDate(r.getUpdatedDate() != null ? r.getUpdatedDate().toString() : null)
                .build();
    }
}
