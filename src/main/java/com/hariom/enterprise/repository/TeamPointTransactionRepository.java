package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.TeamPointTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamPointTransactionRepository extends JpaRepository<TeamPointTransaction, Long> {
    List<TeamPointTransaction> findByTeamIdOrderByDateTimeDesc(Long teamId);
}
