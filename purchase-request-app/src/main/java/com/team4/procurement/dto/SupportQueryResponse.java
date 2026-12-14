
package com.team4.procurement.dto;

import java.time.LocalDateTime;

public record SupportQueryResponse(
    Long queryId,
    Long userId,
    String userName,
    String userEmail,
    String subject,
    String category,
    String description,
    String status,
    String adminResponse,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
