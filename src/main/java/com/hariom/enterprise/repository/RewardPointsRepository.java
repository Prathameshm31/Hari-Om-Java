package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.RewardPoints;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RewardPointsRepository extends JpaRepository<RewardPoints, Long> {
    Optional<RewardPoints> findByRetailerId(Long retailerId);

    List<RewardPoints> findAllByRetailerIdIn(List<Long> retailerIds);

    @Query("SELECT COALESCE(SUM(rp.currentBalance), 0) FROM RewardPoints rp WHERE rp.retailer.isDeleted = false")
    Long getTotalDistributedPoints();
}
