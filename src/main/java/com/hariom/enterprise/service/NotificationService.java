package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.NotificationDto;
import com.hariom.enterprise.entity.NotificationType;

import java.util.List;

public interface NotificationService {
    void create(Long userId, String title, String message, NotificationType type, String link);

    List<NotificationDto> getForUser(Long userId, int limit);

    long getUnreadCount(Long userId);

    void markAsRead(Long userId, Long notificationId);

    void markAllAsRead(Long userId);

    void delete(Long userId, Long notificationId);
}
