package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.DashboardStatsDto;
import com.hariom.enterprise.dto.OrderDto;
import com.hariom.enterprise.dto.RecentRewardTransactionDto;
import com.hariom.enterprise.dto.TimelineDto;
import com.hariom.enterprise.dto.TopRetailerDto;
import com.hariom.enterprise.service.DashboardService;
import com.hariom.enterprise.service.RetailerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/dashboard")
@PreAuthorize("hasRole('ADMIN')")
public class DashboardController {

    @Autowired
    private RetailerService retailerService;

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDto> getStats() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/recent-order-requests")
    public ResponseEntity<List<OrderDto>> getRecentOrderRequests(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(dashboardService.getRecentOrderRequests(limit));
    }

    @GetMapping("/top-retailers")
    public ResponseEntity<List<TopRetailerDto>> getTopRetailers(
            @RequestParam(defaultValue = "rewardPoints") String sortBy,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(retailerService.getTopRetailers(sortBy, search, limit));
    }

    @GetMapping("/recent-transactions")
    public ResponseEntity<List<RecentRewardTransactionDto>> getRecentTransactions(
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(dashboardService.getRecentRewardTransactions(limit));
    }

    @GetMapping("/recent-activities")
    public ResponseEntity<List<TimelineDto>> getRecentActivities(
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(dashboardService.getRecentActivities(limit));
    }
}
