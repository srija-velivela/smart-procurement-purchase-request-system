package com.team4.procurement.dto;

import java.time.LocalDateTime;

public record PurchaseOrderHistoryResponse(
    Long historyId,
    Long purchaseOrderId,
    String poNumber,
    String status,
    String comments,
    String changedByEmail,
    String changedByName,
    String changedByRole,
    LocalDateTime changedAt
) {}
