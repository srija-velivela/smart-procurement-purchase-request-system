package com.team4.procurement.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SupplierPaymentResponse(Long paymentId, Long purchaseOrderId, String poNumber,
    BigDecimal amount, String status, String transactionReference, String initiatedByEmail,
    LocalDateTime initiatedAt, String confirmedByEmail, LocalDateTime confirmedAt, String supplierComments) {}
