package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.*;
import java.util.List;

public interface TeamService {
    // Admin Methods
    TeamDto createTeam(TeamRequest request);
    List<TeamDto> getAllTeams();
    TeamDto getTeamById(Long id);
    TeamDto updateTeam(Long id, TeamRequest request);
    void deleteTeam(Long id);
    
    void assignMembers(Long id, AssignMemberRequest request);
    void removeMember(Long teamId, Long retailerId);
    
    TeamPointTransactionDto addPoints(Long id, TeamPointRequest request, String adminUsername);
    List<TeamPointTransactionDto> getTeamTransactions(Long id);
    
    List<TeamDto> getLeaderboard();

    List<RetailerSummaryDto> getUnassignedRetailers();
    
    // Retailer Methods
    MyTeamDto getMyTeam(Long userId);
}
