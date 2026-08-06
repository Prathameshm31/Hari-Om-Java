package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.AuditLogDto;
import com.hariom.enterprise.entity.AuditLog;
import com.hariom.enterprise.repository.AuditLogRepository;
import com.hariom.enterprise.service.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Override
    public void log(Long adminId, String adminName, String action, Long retailerId,
                    String retailerName, String description, String ipAddress) {
        auditLogRepository.save(AuditLog.builder()
                .adminId(adminId)
                .adminName(adminName)
                .action(action)
                .retailerId(retailerId)
                .retailerName(retailerName)
                .description(description)
                .ipAddress(ipAddress)
                .build());
    }

    @Override
    public List<AuditLogDto> getRecentLogs(int limit) {
        int max = limit <= 0 ? 20 : Math.min(limit, 200);
        return auditLogRepository.findAllByOrderByTimestampDesc(PageRequest.of(0, max))
                .stream()
                .map(a -> AuditLogDto.builder()
                        .id(a.getId())
                        .adminId(a.getAdminId())
                        .adminName(a.getAdminName())
                        .action(a.getAction())
                        .retailerId(a.getRetailerId())
                        .retailerName(a.getRetailerName())
                        .description(a.getDescription())
                        .timestamp(a.getTimestamp() != null ? a.getTimestamp().toString() : null)
                        .build())
                .collect(Collectors.toList());
    }
}
