package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuditLogDto {
    private Long id;
    private Long adminId;
    private String adminName;
    private String action;
    private Long retailerId;
    private String retailerName;
    private String description;
    private String timestamp;
}
