package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.TeamService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/teams")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTeamController {

    @Autowired
    private TeamService teamService;

    @PostMapping
    public ResponseEntity<TeamDto> createTeam(@Valid @RequestBody TeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.createTeam(request));
    }

    @GetMapping
    public ResponseEntity<List<TeamDto>> getAllTeams() {
        return ResponseEntity.ok(teamService.getAllTeams());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamDto> getTeam(@PathVariable Long id) {
        return ResponseEntity.ok(teamService.getTeamById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeamDto> updateTeam(@PathVariable Long id, @Valid @RequestBody TeamRequest request) {
        return ResponseEntity.ok(teamService.updateTeam(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteTeam(@PathVariable Long id) {
        teamService.deleteTeam(id);
        return ResponseEntity.ok(new ApiResponse(true, "Team deleted successfully."));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<ApiResponse> assignMembers(@PathVariable Long id, @Valid @RequestBody AssignMemberRequest request) {
        teamService.assignMembers(id, request);
        return ResponseEntity.ok(new ApiResponse(true, "Members assigned successfully."));
    }

    @DeleteMapping("/{id}/members/{retailerId}")
    public ResponseEntity<ApiResponse> removeMember(@PathVariable Long id, @PathVariable Long retailerId) {
        teamService.removeMember(id, retailerId);
        return ResponseEntity.ok(new ApiResponse(true, "Member removed successfully."));
    }

    @PostMapping("/{id}/points")
    public ResponseEntity<TeamPointTransactionDto> addPoints(@PathVariable Long id,
                                                             @Valid @RequestBody TeamPointRequest request,
                                                             @AuthenticationPrincipal UserDetailsImpl admin) {
        String adminUsername = admin != null ? admin.getUsername() : "ADMIN";
        return ResponseEntity.ok(teamService.addPoints(id, request, adminUsername));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TeamPointTransactionDto>> getTeamTransactions(@PathVariable Long id) {
        return ResponseEntity.ok(teamService.getTeamTransactions(id));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<TeamDto>> getLeaderboard() {
        return ResponseEntity.ok(teamService.getLeaderboard());
    }

    @GetMapping("/unassigned-retailers")
    public ResponseEntity<List<RetailerSummaryDto>> getUnassignedRetailers() {
        return ResponseEntity.ok(teamService.getUnassignedRetailers());
    }
}
