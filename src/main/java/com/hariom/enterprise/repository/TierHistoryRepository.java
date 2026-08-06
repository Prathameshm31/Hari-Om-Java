package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.TierHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TierHistoryRepository extends JpaRepository<TierHistory, Long> {
    List<TierHistory> findByRetailerIdOrderByUpgradeDateDesc(Long retailerId);
}
