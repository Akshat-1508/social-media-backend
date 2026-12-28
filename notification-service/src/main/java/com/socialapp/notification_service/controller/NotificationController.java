package com.socialapp.notification_service.controller;

import com.socialapp.notification_service.entity.Notification;
import com.socialapp.notification_service.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping("/{recipientId}")
    public ResponseEntity<Page<Notification>> getForUser(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @PathVariable Long recipientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (!recipientId.equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot read another user's notifications");
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return ResponseEntity.ok(
                notificationRepository.findByRecipientIdOrderByCreatedAtDesc(
                        recipientId, PageRequest.of(safePage, safeSize))
        );
    }
}
