
package com.team4.procurement.dto;

public record SupplierPerformanceResponse(
    Long supplierId,
    String supplierName,
    long reviewCount,
    double averageRating
) {}
