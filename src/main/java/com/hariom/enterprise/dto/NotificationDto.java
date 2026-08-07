package com.hariom.enterprise.dto;

import com.hariom.enterprise.entity.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class NotificationDto {
    private Long id;
    private String title;
    private String message;
    private NotificationType type;
    private String link;
    private Boolean isRead;
    private LocalDateTime createdDate;
}
