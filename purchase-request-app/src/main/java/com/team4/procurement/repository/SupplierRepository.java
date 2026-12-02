package com.team4.procurement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndSupplierIdNot(String email, Long supplierId);
}
