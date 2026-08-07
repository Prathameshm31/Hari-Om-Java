package com.hariom.enterprise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TeamPointRequest {
    @NotNull(message = "Points value is required")
    private Integer points;
    
    @NotBlank(message = "Reason is required")
    private String reason;
}
