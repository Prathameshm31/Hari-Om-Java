package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserDto {
    private Long id;
    private String name;
    private String email;
    private String companyName;
    private String role;
    private Boolean isActive;
    private String status;
    private String lastLoginTime;
    private String lastLogoutTime;
}
