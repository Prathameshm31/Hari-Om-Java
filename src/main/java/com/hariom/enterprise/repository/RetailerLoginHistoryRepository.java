package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.RetailerLoginHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RetailerLoginHistoryRepository extends JpaRepository<RetailerLoginHistory, Long> {
    List<RetailerLoginHistory> findTop50ByRetailerIdOrderByLoginTimeDesc(Long retailerId);
}
