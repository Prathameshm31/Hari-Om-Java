package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.RewardTransaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RewardTransactionRepository extends JpaRepository<RewardTransaction, Long> {
    List<RewardTransaction> findByRetailerIdOrderByCreatedDateDesc(Long retailerId);

    List<RewardTransaction> findAllByOrderByCreatedDateDesc(Pageable pageable);
}
