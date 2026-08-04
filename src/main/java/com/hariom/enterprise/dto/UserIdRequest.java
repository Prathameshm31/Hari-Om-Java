package com.hariom.enterprise.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserIdRequest {

    @NotNull(message = "userId is required")
    private Long userId;
}
