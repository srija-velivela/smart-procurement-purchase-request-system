package com.team4.procurement.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SupplierAssignmentRequest(
    @NotNull(message = "Supplier ID is required")
    @Positive(message = "Supplier ID must be positive")
    Long supplierId
) {}
