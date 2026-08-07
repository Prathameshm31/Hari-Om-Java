package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {
    boolean existsByTeamName(String teamName);
    boolean existsByTeamNameAndIdNot(String teamName, Long id);
    
    // For Leaderboard
    List<Team> findAllByOrderByTeamPointsDesc();

    long countByTeamPointsGreaterThan(int teamPoints);
}
