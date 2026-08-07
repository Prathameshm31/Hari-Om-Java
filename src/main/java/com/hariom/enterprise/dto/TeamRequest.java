package com.hariom.enterprise.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TeamRequest {
    @NotBlank(message = "Team name is required")
    private String teamName;
    
    private String teamImage;
    
    private String teamDescription;
    
    private Long leaderId;
}
