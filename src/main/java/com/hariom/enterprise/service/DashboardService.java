package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.ActivityDto;
import com.hariom.enterprise.dto.DashboardSummaryDto;

import java.util.List;

public interface DashboardService {
    DashboardSummaryDto getSummary();
    List<ActivityDto> getRecentActivities();
}
