package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {
    List<TeamMember> findByTeamId(Long teamId);
    
    Optional<TeamMember> findByRetailerId(Long retailerId);
    
    boolean existsByRetailerId(Long retailerId);
    
    Optional<TeamMember> findByTeamIdAndRetailerId(Long teamId, Long retailerId);
    
    long countByTeamId(Long teamId);
}
