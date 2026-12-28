package com.team4.procurement.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProcurementBudgetResponse(boolean configured, BigDecimal totalBudget, BigDecimal spentAmount,
    BigDecimal reservedAmount, BigDecimal remainingAmount, String updatedByEmail, LocalDateTime updatedAt) {}
