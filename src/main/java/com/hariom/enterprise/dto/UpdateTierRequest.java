package com.hariom.enterprise.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateTierRequest {
    @NotBlank(message = "Tier is required")
    private String tier;

    private String reason;
}
