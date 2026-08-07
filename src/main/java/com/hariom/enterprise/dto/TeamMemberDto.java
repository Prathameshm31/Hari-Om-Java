package com.hariom.enterprise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamMemberDto {
    private Long id;
    private Long retailerId;
    private String retailerName;
    private String profileImageUrl;
    private String city;
    private LocalDateTime joinedDate;
    private Boolean isLeader;
}
