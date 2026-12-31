
package com.team4.procurement.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.team4.procurement.dto.NotificationResponse;
import com.team4.procurement.dto.ActionRequiredResponse;
import com.team4.procurement.service.ActionRequiredService;
import com.team4.procurement.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final ActionRequiredService actionRequiredService;

    public NotificationController(
            NotificationService notificationService,
            ActionRequiredService actionRequiredService) {
        this.notificationService = notificationService;
        this.actionRequiredService = actionRequiredService;
    }

    @GetMapping
    public List<NotificationResponse> getNotifications(
            Authentication authentication) {
        return notificationService.getMyNotifications(authentication);
    }

    @GetMapping("/action-required")
    public List<ActionRequiredResponse> getActionRequired(
            Authentication authentication) {
        return actionRequiredService.getMyActions(authentication);
    }

    @GetMapping("/unread-count")
    public long getUnreadCount(Authentication authentication) {
        return notificationService.getUnreadCount(authentication);
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Long notificationId,
            Authentication authentication) {

        notificationService.markAsRead(notificationId, authentication);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(
            Authentication authentication) {

        notificationService.markAllAsRead(authentication);
        return ResponseEntity.noContent().build();
    }
}
