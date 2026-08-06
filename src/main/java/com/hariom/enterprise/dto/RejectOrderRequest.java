package com.hariom.enterprise.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectOrderRequest {
    @NotBlank(message = "Rejection reason is required")
    private String reason;
}
