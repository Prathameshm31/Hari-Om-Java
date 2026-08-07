package com.hariom.enterprise.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class AssignMemberRequest {
    @NotEmpty(message = "Retailer IDs list cannot be empty")
    private List<Long> retailerIds;
}
