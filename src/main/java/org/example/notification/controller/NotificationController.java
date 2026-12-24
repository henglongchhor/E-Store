package org.example.notification.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.notification.dto.NotificationResponse;
import org.example.notification.service.NotificationService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Validated
public class NotificationController {
    private final NotificationService service;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getMine(Authentication auth,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Notifications retrieved",
                service.getMine(currentUserResolver.resolve(auth), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                        .map(NotificationResponse::from)));
    }

    @PatchMapping("/me/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(Authentication auth,
            @PathVariable @Positive Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read",
                NotificationResponse.from(service.markRead(currentUserResolver.resolve(auth), id))));
    }
}
