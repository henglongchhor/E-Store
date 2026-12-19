package org.example.notification.repository;

import org.example.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByUserEmailIgnoreCaseOrderByCreatedAtDesc(String email, Pageable pageable);
    Optional<Notification> findByIdAndUserEmailIgnoreCase(Long id, String email);
}
