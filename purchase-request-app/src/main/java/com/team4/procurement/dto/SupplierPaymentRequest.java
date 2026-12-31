package com.team4.procurement.dto;

import jakarta.validation.constraints.Size;

public record SupplierPaymentRequest(
    @Size(max = 120, message = "Transaction reference cannot exceed 120 characters") String transactionReference,
    @Size(max = 1000, message = "Comments cannot exceed 1000 characters") String comments
) {}
