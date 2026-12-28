package com.team4.procurement.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.SupplierProduct;

public interface SupplierProductRepository extends JpaRepository<SupplierProduct, Long> {
    List<SupplierProduct> findBySupplier_SupplierIdOrderByCreatedAtDesc(Long supplierId);
    Optional<SupplierProduct> findByProductIdAndSupplier_SupplierId(Long productId, Long supplierId);
    boolean existsBySupplier_SupplierIdAndProductNameIgnoreCase(Long supplierId, String productName);
    boolean existsBySupplier_SupplierIdAndProductNameIgnoreCaseAndProductIdNot(Long supplierId, String productName, Long productId);
}
