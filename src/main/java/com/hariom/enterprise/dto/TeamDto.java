package com.hariom.enterprise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamDto {
    private Long id;
    private String teamName;
    private String teamCode;
    private String teamImage;
    private String teamDescription;
    private Long leaderId;
    private String leaderName;
    private Integer totalMembers;
    private Integer teamPoints;
    private String status;
    private LocalDateTime createdDate;
    private Integer rank;
    private List<TeamMemberDto> members;
}
