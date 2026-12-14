package com.team4.procurement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PurchaseOrderStatusRequest(
    @NotBlank(message = "New status is required") String status,
    @Size(max = 1000, message = "Comments cannot exceed 1000 characters") String comments
) {}
