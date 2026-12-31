package com.team4.procurement.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Size;

public record PurchaseOrderCreateRequest(
    @FutureOrPresent(message = "Expected delivery date cannot be in the past")
    LocalDate expectedDeliveryDate,
    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    String notes
) {}
