package com.team4.procurement.dto;

import java.time.LocalDateTime;

public record SupplierProductReviewResponse(
    Long reviewId, Long purchaseOrderId, String poNumber, Long supplierId,
    String supplierName, String productName, String reviewerName,
    Integer rating, String comments, LocalDateTime createdAt
) {}
