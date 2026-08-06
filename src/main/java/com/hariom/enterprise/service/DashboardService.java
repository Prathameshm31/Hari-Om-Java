package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.DashboardStatsDto;
import com.hariom.enterprise.dto.OrderDto;
import com.hariom.enterprise.dto.RecentRewardTransactionDto;
import com.hariom.enterprise.dto.TimelineDto;

import java.util.List;

public interface DashboardService {
    DashboardStatsDto getStats();

    List<OrderDto> getRecentOrderRequests(int limit);

    List<RecentRewardTransactionDto> getRecentRewardTransactions(int limit);

    List<TimelineDto> getRecentActivities(int limit);
}
