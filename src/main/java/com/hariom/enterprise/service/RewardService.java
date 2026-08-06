package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.RewardInfoDto;
import com.hariom.enterprise.dto.RewardTransactionDto;
import com.hariom.enterprise.dto.TierHistoryDto;
import com.hariom.enterprise.entity.Retailer;
import com.hariom.enterprise.entity.RewardPoints;
import com.hariom.enterprise.entity.RewardTransactionType;
import com.hariom.enterprise.entity.Tier;

import java.math.BigDecimal;
import java.util.List;

public interface RewardService {
    RewardPoints getOrCreateAccount(Retailer retailer);

    RewardInfoDto getRewardInfo(Retailer retailer, BigDecimal totalPurchase);

    void addPoints(Retailer retailer, RewardTransactionType type, int earned, String remarks);

    void addPoints(Retailer retailer, RewardTransactionType type, int earned, String remarks, String createdBy);

    void deductPoints(Retailer retailer, int points, String remarks);

    void deductPoints(Retailer retailer, int points, String remarks, String createdBy);

    void adjustPoints(Retailer retailer, String type, int points, String remarks, String createdBy);

    Tier changeTier(Retailer retailer, Tier newTier, String reason, BigDecimal totalPurchaseValue);

    Tier evaluateAndUpgrade(Retailer retailer, BigDecimal totalPurchase);

    int computeOrderPoints(BigDecimal finalAmount, Tier tier);

    List<RewardTransactionDto> getRewardHistory(Long retailerId);

    List<TierHistoryDto> getTierHistory(Long retailerId);
}
