package com.team4.procurement.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.PurchaseOrderHistory;

public interface PurchaseOrderHistoryRepository extends JpaRepository<PurchaseOrderHistory, Long> {
    List<PurchaseOrderHistory> findByPurchaseOrder_PurchaseOrderIdOrderByChangedAtAsc(Long purchaseOrderId);
}
