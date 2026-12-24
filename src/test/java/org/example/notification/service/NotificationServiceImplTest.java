package org.example.notification.service;

import org.example.common.exception.ResourceNotFoundException;
import org.example.notification.entity.Notification;
import org.example.notification.repository.NotificationRepository;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceImplTest {

    @Test
    void listingAndMarkingReadAreScopedByLocalUserId() {
        NotificationRepository repository = mock(NotificationRepository.class);
        NotificationServiceImpl service = new NotificationServiceImpl(repository, mock(UserRepository.class));
        User user = new User();
        user.setId(41L);
        Notification notification = new Notification();
        when(repository.findByUserIdOrderByCreatedAtDesc(41L, Pageable.unpaged()))
                .thenReturn(Page.empty());
        when(repository.findByIdAndUserId(9L, 41L)).thenReturn(Optional.of(notification));
        when(repository.save(notification)).thenReturn(notification);

        service.getMine(user, Pageable.unpaged());
        assertSame(notification, service.markRead(user, 9L));

        verify(repository).findByUserIdOrderByCreatedAtDesc(41L, Pageable.unpaged());
        verify(repository).findByIdAndUserId(9L, 41L);
    }

    @Test
    void cannotMarkAnotherUsersNotificationRead() {
        NotificationRepository repository = mock(NotificationRepository.class);
        NotificationServiceImpl service = new NotificationServiceImpl(repository, mock(UserRepository.class));
        User user = new User();
        user.setId(41L);
        when(repository.findByIdAndUserId(9L, 41L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.markRead(user, 9L));
        verify(repository).findByIdAndUserId(9L, 41L);
    }
}
