package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.AuditLogDto;

import java.util.List;

public interface AuditLogService {
    void log(Long adminId, String adminName, String action, Long retailerId,
             String retailerName, String description, String ipAddress);

    List<AuditLogDto> getRecentLogs(int limit);
}
