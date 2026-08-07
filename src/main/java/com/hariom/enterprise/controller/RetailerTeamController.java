package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.MyTeamDto;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.TeamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/retailer")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class RetailerTeamController {

    @Autowired
    private TeamService teamService;

    @GetMapping("/my-team")
    public ResponseEntity<MyTeamDto> getMyTeam(@AuthenticationPrincipal UserDetailsImpl userDetails) {
        return ResponseEntity.ok(teamService.getMyTeam(userDetails.getId()));
    }
}
