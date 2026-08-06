package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Tier;
import com.hariom.enterprise.entity.TierMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TierMasterRepository extends JpaRepository<TierMaster, Long> {
    Optional<TierMaster> findByTierName(Tier tierName);

    List<TierMaster> findAllByOrderByDisplayOrderAsc();
}
