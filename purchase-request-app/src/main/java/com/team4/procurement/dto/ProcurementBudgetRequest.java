package com.team4.procurement.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record ProcurementBudgetRequest(@NotNull @DecimalMin(value="0.01", message="Budget must be greater than zero") BigDecimal totalBudget) {}
