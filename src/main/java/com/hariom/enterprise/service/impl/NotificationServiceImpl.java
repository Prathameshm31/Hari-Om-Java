package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.NotificationDto;
import com.hariom.enterprise.entity.Notification;
import com.hariom.enterprise.entity.NotificationType;
import com.hariom.enterprise.repository.NotificationRepository;
import com.hariom.enterprise.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Override
    public void create(Long userId, String title, String message, NotificationType type, String link) {
        if (userId == null) {
            return;
        }
        notificationRepository.save(Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .type(type != null ? type : NotificationType.SYSTEM)
                .link(link)
                .isRead(false)
                .build());
    }

    @Override
    public List<NotificationDto> getForUser(Long userId, int limit) {
        List<Notification> notifications = limit > 0
                ? notificationRepository.findTop50ByUserIdOrderByCreatedDateDesc(userId).stream()
                        .limit(limit)
                        .collect(Collectors.toList())
                : notificationRepository.findByUserIdOrderByCreatedDateDesc(userId);
        return notifications.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Override
    public void markAsRead(Long userId, Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                n.setIsRead(true);
                notificationRepository.save(n);
            }
        });
    }

    @Override
    public void markAllAsRead(Long userId) {
        notificationRepository.findByUserIdOrderByCreatedDateDesc(userId)
                .stream()
                .filter(n -> !n.getIsRead())
                .forEach(n -> {
                    n.setIsRead(true);
                    notificationRepository.save(n);
                });
    }

    @Override
    public void delete(Long userId, Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                notificationRepository.delete(n);
            }
        });
    }

    private NotificationDto toDto(Notification n) {
        return NotificationDto.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .link(n.getLink())
                .isRead(n.getIsRead())
                .createdDate(n.getCreatedDate())
                .build();
    }
}
