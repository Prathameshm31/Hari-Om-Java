package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NameValueDto {
    private String name;
    private double value;
}
