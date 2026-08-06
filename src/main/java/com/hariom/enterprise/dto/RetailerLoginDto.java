package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RetailerLoginDto {
    private Long id;
    private String loginTime;
    private String logoutTime;
    private String ipAddress;
    private String deviceInfo;
}
