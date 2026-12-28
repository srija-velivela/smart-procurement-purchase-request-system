package com.team4.procurement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PurchaseOrderResponse(
    Long purchaseOrderId,
    String poNumber,
    Long requestId,
    Long requestNumber,
    String itemName,
    int quantity,
    String requesterName,
    String department,
    Long supplierId,
    String supplierName,
    String supplierEmail,
    BigDecimal totalAmount,
    LocalDate expectedDeliveryDate,
    String status,
    String notes,
    String createdByEmail,
    LocalDateTime createdAt,
    LocalDateTime orderPlacedAt,
    LocalDateTime acknowledgedAt,
    LocalDateTime shippedAt,
    LocalDateTime deliveryReportedAt,
    LocalDateTime deliveredAt,
    LocalDateTime completedAt,
    String paymentStatus,
    String paymentReference,
    LocalDateTime paymentInitiatedAt,
    LocalDateTime paymentConfirmedAt
) {}
