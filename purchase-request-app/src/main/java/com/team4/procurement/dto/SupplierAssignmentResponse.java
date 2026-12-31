package com.team4.procurement.dto;

import java.time.LocalDateTime;

public record SupplierAssignmentResponse(
    Long assignmentId,
    Long requestId,
    Long supplierId,
    String supplierName,
    String supplierEmail,
    String assignedByEmail,
    String assignedByName,
    LocalDateTime assignedAt,
    boolean active
) {}
