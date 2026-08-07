package com.hariom.enterprise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamPointTransactionDto {
    private Long id;
    private Integer previousPoints;
    private Integer updatedPoints;
    private Integer difference;
    private String reason;
    private String updatedBy;
    private LocalDateTime dateTime;
}
