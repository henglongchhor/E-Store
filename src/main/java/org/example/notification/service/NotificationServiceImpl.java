package org.example.notification.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.ResourceNotFoundException;
import org.example.notification.entity.Notification;
import org.example.notification.repository.NotificationRepository;
import org.example.user.repository.UserRepository;
import org.example.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository repository;
    private final UserRepository userRepository;

    @Override public Page<Notification> getMine(User user, Pageable pageable) {
        return repository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
    }

    @Override @Transactional
    public Notification markRead(User user, Long id) {
        Notification n = repository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        if (n.getReadAt() == null) n.setReadAt(LocalDateTime.now());
        return repository.save(n);
    }

    @Override @Transactional
    public void notifyUser(Long userId, String title, String message) {
        userRepository.findById(userId).ifPresent(user -> {
            Notification n = new Notification();
            n.setUser(user);
            n.setTitle(title);
            n.setMessage(message);
            repository.save(n);
        });
    }
}
