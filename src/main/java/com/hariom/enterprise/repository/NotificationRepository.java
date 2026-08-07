package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedDateDesc(Long userId);

    List<Notification> findTop50ByUserIdOrderByCreatedDateDesc(Long userId);

    long countByUserIdAndIsReadFalse(Long userId);
}
