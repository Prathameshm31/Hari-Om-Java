package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.RewardInfoDto;
import com.hariom.enterprise.dto.RewardTransactionDto;
import com.hariom.enterprise.dto.TierHistoryDto;
import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.repository.*;
import com.hariom.enterprise.service.NotificationService;
import com.hariom.enterprise.service.RewardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RewardServiceImpl implements RewardService {

    @Autowired
    private RewardPointsRepository rewardPointsRepository;

    @Autowired
    private RewardTransactionRepository rewardTransactionRepository;

    @Autowired
    private TierMasterRepository tierMasterRepository;

    @Autowired
    private TierHistoryRepository tierHistoryRepository;

    @Autowired
    private RetailerActivityRepository activityRepository;

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private NotificationService notificationService;

    @Override
    @Transactional
    public RewardPoints getOrCreateAccount(Retailer retailer) {
        return rewardPointsRepository.findByRetailerId(retailer.getId())
                .orElseGet(() -> rewardPointsRepository.save(RewardPoints.builder()
                        .retailer(retailer)
                        .currentBalance(0)
                        .lifetimeEarned(0)
                        .pointsRedeemed(0)
                        .build()));
    }

    @Override
    public RewardInfoDto getRewardInfo(Retailer retailer, BigDecimal totalPurchase) {
        RewardPoints account = getOrCreateAccount(retailer);
        List<TierMaster> tiers = tierMasterRepository.findAllByOrderByDisplayOrderAsc();
        TierMaster current = tiers.stream()
                .filter(t -> t.getTierName() == retailer.getTier())
                .findFirst()
                .orElse(null);
        TierMaster next = null;
        if (current != null) {
            next = tiers.stream()
                    .filter(t -> t.getDisplayOrder() != null && current.getDisplayOrder() != null
                            && t.getDisplayOrder() > current.getDisplayOrder())
                    .findFirst()
                    .orElse(null);
        }
        if (next == null && !tiers.isEmpty()) {
            next = tiers.get(tiers.size() - 1);
            if (current != null && next.getTierName() == current.getTierName()) {
                next = null;
            }
        }

        int progress = 0;
        BigDecimal remaining = BigDecimal.ZERO;
        if (next != null && next.getMinPurchaseValue() != null
                && next.getMinPurchaseValue().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal total = totalPurchase == null ? BigDecimal.ZERO : totalPurchase;
            remaining = next.getMinPurchaseValue().subtract(total).max(BigDecimal.ZERO);
            double pct = total.doubleValue() / next.getMinPurchaseValue().doubleValue() * 100.0;
            progress = (int) Math.min(100, Math.floor(pct));
        }

        return RewardInfoDto.builder()
                .currentBalance(account.getCurrentBalance())
                .lifetimeEarned(account.getLifetimeEarned())
                .pointsRedeemed(account.getPointsRedeemed())
                .availablePoints(account.getCurrentBalance())
                .currentTier(retailer.getTier().name())
                .nextTier(next != null ? next.getTierName().name() : null)
                .purchaseForNextTier(next != null ? next.getMinPurchaseValue() : null)
                .remainingPurchaseForNextTier(remaining)
                .tierProgressPercent(progress)
                .build();
    }

    @Override
    @Transactional
    public void addPoints(Retailer retailer, RewardTransactionType type, int earned, String remarks) {
        addPoints(retailer, type, earned, remarks, null);
    }

    @Override
    @Transactional
    public void addPoints(Retailer retailer, RewardTransactionType type, int earned, String remarks, String createdBy) {
        if (earned <= 0) return;
        RewardPoints account = getOrCreateAccount(retailer);
        int newBalance = account.getCurrentBalance() + earned;
        account.setCurrentBalance(newBalance);
        account.setLifetimeEarned(account.getLifetimeEarned() + earned);
        rewardPointsRepository.save(account);

        rewardTransactionRepository.save(RewardTransaction.builder()
                .retailer(retailer)
                .type(type)
                .pointsEarned(earned)
                .pointsRedeemed(0)
                .balanceAfter(newBalance)
                .remarks(remarks)
                .createdBy(createdBy != null ? createdBy : "SYSTEM")
                .build());

        if (retailer.getUser() != null) {
            notificationService.create(retailer.getUser().getId(),
                    "Reward points credited",
                    earned + " points were added to your reward balance. New balance: " + newBalance + " points.",
                    NotificationType.REWARD, "/my-rewards");
        }
    }

    @Override
    @Transactional
    public void deductPoints(Retailer retailer, int points, String remarks) {
        deductPoints(retailer, points, remarks, null);
    }

    @Override
    @Transactional
    public void deductPoints(Retailer retailer, int points, String remarks, String createdBy) {
        if (points <= 0) throw new CustomException("Points must be at least 1.");
        RewardPoints account = getOrCreateAccount(retailer);
        if (account.getCurrentBalance() < points) {
            throw new CustomException("Insufficient reward points. Available balance: " + account.getCurrentBalance());
        }
        int newBalance = account.getCurrentBalance() - points;
        account.setCurrentBalance(newBalance);
        account.setPointsRedeemed(account.getPointsRedeemed() + points);
        rewardPointsRepository.save(account);

        rewardTransactionRepository.save(RewardTransaction.builder()
                .retailer(retailer)
                .type(RewardTransactionType.DEDUCT)
                .pointsEarned(0)
                .pointsRedeemed(points)
                .balanceAfter(newBalance)
                .remarks(remarks)
                .createdBy(createdBy != null ? createdBy : "SYSTEM")
                .build());

        if (retailer.getUser() != null) {
            notificationService.create(retailer.getUser().getId(),
                    "Reward points debited",
                    points + " points were deducted from your reward balance. New balance: " + newBalance + " points.",
                    NotificationType.REWARD, "/my-rewards");
        }
    }

    @Override
    @Transactional
    public void adjustPoints(Retailer retailer, String type, int points, String remarks, String createdBy) {
        if ("DEDUCT".equalsIgnoreCase(type)) {
            deductPoints(retailer, points, remarks, createdBy);
        } else if ("ADD".equalsIgnoreCase(type)) {
            addPoints(retailer, RewardTransactionType.BONUS, points, remarks, createdBy);
        } else {
            throw new CustomException("Invalid type. Allowed types: ADD, DEDUCT");
        }
    }

    @Override
    @Transactional
    public Tier changeTier(Retailer retailer, Tier newTier, String reason, BigDecimal totalPurchaseValue) {
        if (newTier == null) throw new CustomException("Invalid tier.");
        Tier previous = retailer.getTier();
        if (previous == newTier) return previous;
        retailer.setTier(newTier);
        retailerRepository.save(retailer);

        tierHistoryRepository.save(TierHistory.builder()
                .retailer(retailer)
                .previousTier(previous)
                .newTier(newTier)
                .reason(reason)
                .totalPurchaseValue(totalPurchaseValue)
                .build());

        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.TIER_UPGRADE)
                .message("Tier changed from " + previous.name() + " to " + newTier.name()
                        + (reason != null && !reason.isBlank() ? " — " + reason : ""))
                .build());

        if (retailer.getUser() != null) {
            notificationService.create(retailer.getUser().getId(),
                    "Tier updated",
                    "Your reward tier was updated from " + previous.name() + " to " + newTier.name() + ".",
                    NotificationType.REWARD, "/my-rewards");
        }
        return newTier;
    }

    @Override
    @Transactional
    public Tier evaluateAndUpgrade(Retailer retailer, BigDecimal totalPurchase) {
        List<TierMaster> tiers = tierMasterRepository.findAllByOrderByDisplayOrderAsc();
        Tier current = retailer.getTier();
        BigDecimal purchase = totalPurchase == null ? BigDecimal.ZERO : totalPurchase;

        Tier highestEligible = current;
        for (TierMaster tm : tiers) {
            if (tm.getMinPurchaseValue() != null && purchase.compareTo(tm.getMinPurchaseValue()) >= 0) {
                highestEligible = tm.getTierName();
            }
        }

        if (highestEligible != current) {
            Tier newTier = changeTier(retailer, highestEligible,
                    "Total Purchase exceeded ₹" + tierMasterRepository.findByTierName(highestEligible)
                            .map(t -> t.getMinPurchaseValue().toPlainString())
                            .orElse("0") + ".", purchase);
            tierMasterRepository.findByTierName(newTier).ifPresent(tm -> {
                if (tm.getBonusPoints() != null && tm.getBonusPoints() > 0) {
                    addPoints(retailer, RewardTransactionType.TIER_BONUS, tm.getBonusPoints(),
                            "Tier upgrade bonus for reaching " + newTier.name());
                }
            });
            return newTier;
        }
        return current;
    }

    @Override
    public int computeOrderPoints(BigDecimal finalAmount, Tier tier) {
        int rate = tierMasterRepository.findByTierName(tier)
                .map(t -> t.getRewardRate() != null ? t.getRewardRate() : 3)
                .orElse(3);
        if (finalAmount == null) return 0;
        long thousands = finalAmount.divide(BigDecimal.valueOf(1000), 0, RoundingMode.DOWN).longValue();
        return (int) (thousands * rate);
    }

    @Override
    public List<RewardTransactionDto> getRewardHistory(Long retailerId) {
        List<RewardTransaction> txs = rewardTransactionRepository.findByRetailerIdOrderByCreatedDateDesc(retailerId);
        return txs.stream().map(t -> RewardTransactionDto.builder()
                        .id(t.getId())
                        .date(t.getCreatedDate() != null ? t.getCreatedDate().toString() : null)
                        .type(t.getType().name())
                        .pointsEarned(t.getPointsEarned())
                        .pointsRedeemed(t.getPointsRedeemed())
                        .balance(t.getBalanceAfter())
                        .remarks(t.getRemarks())
                        .createdBy(t.getCreatedBy())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<TierHistoryDto> getTierHistory(Long retailerId) {
        List<TierHistory> histories = tierHistoryRepository.findByRetailerIdOrderByUpgradeDateDesc(retailerId);
        return histories.stream().map(h -> TierHistoryDto.builder()
                        .id(h.getId())
                        .previousTier(h.getPreviousTier() != null ? h.getPreviousTier().name() : null)
                        .newTier(h.getNewTier().name())
                        .upgradeDate(h.getUpgradeDate() != null ? h.getUpgradeDate().toString() : null)
                        .reason(h.getReason())
                        .totalPurchaseValue(h.getTotalPurchaseValue())
                        .build())
                .collect(Collectors.toList());
    }
}
