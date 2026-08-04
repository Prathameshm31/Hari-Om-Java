package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;

@Data
@Builder
public class ActivityDto {
    private String message;
    private LocalDate date;
}
