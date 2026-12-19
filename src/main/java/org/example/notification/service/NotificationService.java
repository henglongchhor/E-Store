package org.example.notification.service;

import org.example.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    Page<Notification> getMine(String email, Pageable pageable);
    Notification markRead(String email, Long id);
    void notifyUser(Long userId, String title, String message);
}
