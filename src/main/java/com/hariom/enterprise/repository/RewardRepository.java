package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Reward;
import com.hariom.enterprise.entity.RewardStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RewardRepository extends JpaRepository<Reward, Long>, JpaSpecificationExecutor<Reward> {
    Optional<Reward> findByIdAndIsDeletedFalse(Long id);

    List<Reward> findByIsDeletedFalseOrderByCreatedDateDesc(Pageable pageable);

    long countByIsDeletedFalse();

    long countByIsDeletedFalseAndStatus(RewardStatus status);
}
