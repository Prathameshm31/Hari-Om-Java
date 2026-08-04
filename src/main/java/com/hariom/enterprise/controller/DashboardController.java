package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.ActivityDto;
import com.hariom.enterprise.dto.DashboardSummaryDto;
import com.hariom.enterprise.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryDto> getSummary() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }

    @GetMapping("/activity")
    public ResponseEntity<List<ActivityDto>> getRecentActivity() {
        return ResponseEntity.ok(dashboardService.getRecentActivities());
    }
}
