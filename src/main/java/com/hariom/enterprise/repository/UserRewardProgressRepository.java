package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.RewardClaimStatus;
import com.hariom.enterprise.entity.UserRewardProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRewardProgressRepository extends JpaRepository<UserRewardProgress, Long> {
    Optional<UserRewardProgress> findByUserIdAndRewardId(Long userId, Long rewardId);

    List<UserRewardProgress> findByUserId(Long userId);

    long countByStatus(RewardClaimStatus status);

    @Query("SELECT p.reward.id, COUNT(p.id) FROM UserRewardProgress p " +
            "WHERE p.status IN :statuses GROUP BY p.reward.id")
    List<Object[]> countByRewardGrouped(@Param("statuses") Collection<RewardClaimStatus> statuses);
}
