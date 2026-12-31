
package com.team4.procurement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.team4.procurement.entity.PurchaseOrder;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    Optional<PurchaseOrder> findByPurchaseRequest_RequestId(Long requestId);

    List<PurchaseOrder> findAllByOrderByCreatedAtDesc();

    @Query(
        value = "SELECT * FROM purchase_orders WHERE purchase_order_id = :id FOR UPDATE",
        nativeQuery = true
    )
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);
}
