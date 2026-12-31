package com.team4.procurement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record SupplierProductReviewRequest(
    @Min(value = 1, message = "Rating must be between 1 and 5")
    @Max(value = 5, message = "Rating must be between 1 and 5")
    Integer rating,
    @Size(max = 1500, message = "Review must be 1500 characters or fewer")
    String comments
) {}
