package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MonthValueDto {
    private String label;
    private double value;
}
