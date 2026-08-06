package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TimelineDto {
    private Long id;
    private String type;
    private String message;
    private String date;
}
