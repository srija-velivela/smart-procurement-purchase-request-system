package com.team4.procurement.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.SupplierProductReview;

public interface SupplierProductReviewRepository extends JpaRepository<SupplierProductReview, Long> {
    boolean existsByPurchaseOrder_PurchaseOrderId(Long purchaseOrderId);
    List<SupplierProductReview> findAllByOrderByCreatedAtDesc();
    List<SupplierProductReview> findByReviewer_UserId(Long userId);
}
