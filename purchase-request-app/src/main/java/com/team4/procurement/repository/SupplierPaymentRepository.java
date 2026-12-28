package com.team4.procurement.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.SupplierPayment;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment, Long> {
    Optional<SupplierPayment> findByPurchaseOrder_PurchaseOrderId(Long purchaseOrderId);
}
