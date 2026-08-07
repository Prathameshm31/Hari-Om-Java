package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TeamServiceImpl implements TeamService {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Autowired
    private TeamPointTransactionRepository transactionRepository;

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private NotificationService notificationService;

    @Override
    @Transactional
    public TeamDto createTeam(TeamRequest request) {
        if (teamRepository.existsByTeamName(request.getTeamName())) {
            throw new CustomException("Team name already exists");
        }

        Retailer leader = null;
        if (request.getLeaderId() != null) {
            leader = retailerRepository.findById(request.getLeaderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Leader not found"));
        }

        Team team = Team.builder()
                .teamName(request.getTeamName())
                .teamCode("TM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase())
                .teamImage(request.getTeamImage())
                .teamDescription(request.getTeamDescription())
                .teamLeader(leader)
                .totalMembers(0)
                .teamPoints(0)
                .status(TeamStatus.ACTIVE)
                .build();

        Team savedTeam = teamRepository.save(team);
        return mapToDto(savedTeam);
    }

    @Override
    public List<TeamDto> getAllTeams() {
        return mapWithRanks(teamRepository.findAllByOrderByTeamPointsDesc());
    }

    @Override
    public TeamDto getTeamById(Long id) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));
        return mapToDto(team, computeRank(team.getTeamPoints()), mapMembers(team));
    }

    @Override
    @Transactional
    public TeamDto updateTeam(Long id, TeamRequest request) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        if (teamRepository.existsByTeamNameAndIdNot(request.getTeamName(), id)) {
            throw new CustomException("Team name already exists");
        }

        Retailer leader = null;
        if (request.getLeaderId() != null) {
            leader = retailerRepository.findById(request.getLeaderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Leader not found"));
        }

        team.setTeamName(request.getTeamName());
        team.setTeamImage(request.getTeamImage());
        team.setTeamDescription(request.getTeamDescription());
        team.setTeamLeader(leader);

        return mapToDto(teamRepository.save(team));
    }

    @Override
    @Transactional
    public void deleteTeam(Long id) {
        if (!teamRepository.existsById(id)) {
            throw new ResourceNotFoundException("Team not found");
        }
        
        List<TeamMember> members = teamMemberRepository.findByTeamId(id);
        teamMemberRepository.deleteAll(members);
        
        List<TeamPointTransaction> transactions = transactionRepository.findByTeamIdOrderByDateTimeDesc(id);
        transactionRepository.deleteAll(transactions);
        
        teamRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void assignMembers(Long id, AssignMemberRequest request) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        for (Long retailerId : request.getRetailerIds()) {
            if (teamMemberRepository.existsByRetailerId(retailerId)) {
                throw new CustomException("Retailer " + retailerId + " is already in a team");
            }

            Retailer retailer = retailerRepository.findById(retailerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Retailer not found"));

            TeamMember member = TeamMember.builder()
                    .team(team)
                    .retailer(retailer)
                    .build();

            teamMemberRepository.save(member);

            if (retailer.getUser() != null) {
                notificationService.create(retailer.getUser().getId(),
                        "Added to team",
                        "You were added to the team " + team.getTeamName() + ".",
                        NotificationType.TEAM, "/my-team");
            }
        }

        updateTeamMemberCount(team);
    }

    @Override
    @Transactional
    public void removeMember(Long teamId, Long retailerId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        TeamMember member = teamMemberRepository.findByTeamIdAndRetailerId(teamId, retailerId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found in team"));

        teamMemberRepository.delete(member);
        updateTeamMemberCount(team);

        if (member.getRetailer() != null && member.getRetailer().getUser() != null) {
            notificationService.create(member.getRetailer().getUser().getId(),
                    "Removed from team",
                    "You were removed from the team " + team.getTeamName() + ".",
                    NotificationType.TEAM, "/my-team");
        }
    }

    @Override
    @Transactional
    public TeamPointTransactionDto addPoints(Long id, TeamPointRequest request, String adminUsername) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        int previousPoints = team.getTeamPoints() == null ? 0 : team.getTeamPoints();
        int updatedPoints = previousPoints + request.getPoints();

        team.setTeamPoints(updatedPoints);
        teamRepository.save(team);

        TeamPointTransaction transaction = TeamPointTransaction.builder()
                .team(team)
                .previousPoints(previousPoints)
                .updatedPoints(updatedPoints)
                .difference(request.getPoints())
                .reason(request.getReason())
                .updatedBy(adminUsername)
                .build();

        TeamPointTransaction savedTx = transactionRepository.save(transaction);

        teamMemberRepository.findByTeamId(team.getId()).forEach(tm -> {
            if (tm.getRetailer() != null && tm.getRetailer().getUser() != null) {
                notificationService.create(tm.getRetailer().getUser().getId(),
                        "Team points updated",
                        "Team " + team.getTeamName() + " received " + request.getPoints()
                                + " points. Current total: " + updatedPoints + ".",
                        NotificationType.TEAM, "/my-team");
            }
        });

        return mapToTransactionDto(savedTx);
    }

    @Override
    public List<TeamPointTransactionDto> getTeamTransactions(Long id) {
        if (!teamRepository.existsById(id)) {
            throw new ResourceNotFoundException("Team not found");
        }
        return transactionRepository.findByTeamIdOrderByDateTimeDesc(id).stream()
                .map(this::mapToTransactionDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<TeamDto> getLeaderboard() {
        return mapWithRanks(teamRepository.findAllByOrderByTeamPointsDesc());
    }

    @Override
    public List<RetailerSummaryDto> getUnassignedRetailers() {
        java.util.Set<Long> assignedRetailerIds = teamMemberRepository.findAll().stream()
                .map(tm -> tm.getRetailer().getId())
                .collect(Collectors.toSet());

        return retailerRepository.findAllByIsDeletedFalse().stream()
                .filter(r -> !assignedRetailerIds.contains(r.getId()))
                .map(this::toRetailerSummaryDto)
                .collect(Collectors.toList());
    }

    @Override
    public MyTeamDto getMyTeam(Long userId) {
        Retailer retailer = retailerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Retailer not found"));

        TeamMember member = teamMemberRepository.findByRetailerId(retailer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Retailer does not belong to any team"));

        Team team = member.getTeam();

        return MyTeamDto.builder()
                .team(mapToDto(team, computeRank(team.getTeamPoints()), null))
                .members(mapMembers(team))
                .build();
    }

    private void updateTeamMemberCount(Team team) {
        long count = teamMemberRepository.countByTeamId(team.getId());
        team.setTotalMembers((int) count);
        teamRepository.save(team);
    }

    private TeamDto mapToDto(Team team) {
        return mapToDto(team, null, null);
    }

    private TeamDto mapToDto(Team team, Integer rank, List<TeamMemberDto> members) {
        return TeamDto.builder()
                .id(team.getId())
                .teamName(team.getTeamName())
                .teamCode(team.getTeamCode())
                .teamImage(team.getTeamImage())
                .teamDescription(team.getTeamDescription())
                .leaderId(team.getTeamLeader() != null ? team.getTeamLeader().getId() : null)
                .leaderName(team.getTeamLeader() != null && team.getTeamLeader().getUser() != null 
                        ? team.getTeamLeader().getUser().getFullName() : null)
                .totalMembers(team.getTotalMembers())
                .teamPoints(team.getTeamPoints())
                .status(team.getStatus() != null ? team.getStatus().name() : null)
                .createdDate(team.getCreatedDate())
                .rank(rank)
                .members(members)
                .build();
    }

    private Integer computeRank(Integer teamPoints) {
        int points = teamPoints == null ? 0 : teamPoints;
        return (int) teamRepository.countByTeamPointsGreaterThan(points) + 1;
    }

    private List<TeamDto> mapWithRanks(List<Team> teams) {
        List<TeamDto> result = new ArrayList<>();
        for (int i = 0; i < teams.size(); i++) {
            result.add(mapToDto(teams.get(i), i + 1, null));
        }
        return result;
    }

    private List<TeamMemberDto> mapMembers(Team team) {
        return teamMemberRepository.findByTeamId(team.getId()).stream()
                .map(tm -> TeamMemberDto.builder()
                        .id(tm.getId())
                        .retailerId(tm.getRetailer().getId())
                        .retailerName(tm.getRetailer().getUser() != null ? tm.getRetailer().getUser().getFullName() : "")
                        .profileImageUrl(tm.getRetailer().getProfileImageUrl())
                        .city(tm.getRetailer().getCity())
                        .joinedDate(tm.getJoinedDate())
                        .isLeader(team.getTeamLeader() != null && team.getTeamLeader().getId().equals(tm.getRetailer().getId()))
                        .build())
                .collect(Collectors.toList());
    }

    private RetailerSummaryDto toRetailerSummaryDto(Retailer retailer) {
        User user = retailer.getUser();
        return RetailerSummaryDto.builder()
                .id(retailer.getId())
                .name(user != null ? user.getFullName() : retailer.getShopName())
                .shopName(retailer.getShopName())
                .mobileNumber(user != null ? user.getMobileNumber() : null)
                .email(user != null ? user.getEmail() : null)
                .city(retailer.getCity())
                .tier(retailer.getTier() != null ? retailer.getTier().name() : null)
                .isActive(user != null && Boolean.TRUE.equals(user.getIsActive()))
                .profileImageUrl(retailer.getProfileImageUrl())
                .build();
    }

    private TeamPointTransactionDto mapToTransactionDto(TeamPointTransaction tx) {
        return TeamPointTransactionDto.builder()
                .id(tx.getId())
                .previousPoints(tx.getPreviousPoints())
                .updatedPoints(tx.getUpdatedPoints())
                .difference(tx.getDifference())
                .reason(tx.getReason())
                .updatedBy(tx.getUpdatedBy())
                .dateTime(tx.getDateTime())
                .build();
    }
}
