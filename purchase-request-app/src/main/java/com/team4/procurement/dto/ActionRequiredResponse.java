package com.team4.procurement.dto;

import java.time.LocalDateTime;

public record ActionRequiredResponse(
    String actionKey,
    String title,
    String message,
    String targetPage,
    Long targetId,
    String status,
    LocalDateTime createdAt,
    long ageDays
) {}
