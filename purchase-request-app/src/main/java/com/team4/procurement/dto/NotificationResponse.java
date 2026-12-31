
package com.team4.procurement.dto;

import java.time.LocalDateTime;

public record NotificationResponse(
    Long notificationId,
    String title,
    String message,
    String type,
    String targetPage,
    Long targetId,
    boolean unread,
    LocalDateTime createdAt
) {}
