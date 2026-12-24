package org.example.notification.service;

import org.example.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.example.user.entity.User;

public interface NotificationService {
    Page<Notification> getMine(User user, Pageable pageable);
    Notification markRead(User user, Long id);
    void notifyUser(Long userId, String title, String message);
}
