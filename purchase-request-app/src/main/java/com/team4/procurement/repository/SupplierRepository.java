package com.team4.procurement.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    boolean existsByEmailIgnoreCase(String email);
    java.util.Optional<Supplier> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndSupplierIdNot(String email, Long supplierId);
    List<Supplier> findByStatusIgnoreCaseOrderBySupplierNameAsc(String status);
}
