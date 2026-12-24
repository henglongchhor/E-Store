package org.example.notification.dto;

import lombok.Builder;
import lombok.Getter;
import org.example.notification.entity.Notification;

import java.time.LocalDateTime;

@Getter @Builder
public class NotificationResponse {
    private Long id;
    private String title;
    private String message;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    public static NotificationResponse from(Notification n) {
        return NotificationResponse.builder().id(n.getId()).title(n.getTitle())
                .message(n.getMessage()).createdAt(n.getCreatedAt()).readAt(n.getReadAt()).build();
    }
}
