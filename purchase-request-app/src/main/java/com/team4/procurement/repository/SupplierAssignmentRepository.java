package com.team4.procurement.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.SupplierAssignment;

public interface SupplierAssignmentRepository extends JpaRepository<SupplierAssignment, Long> {
    Optional<SupplierAssignment> findFirstByPurchaseRequest_RequestIdAndActiveTrue(Long requestId);
    List<SupplierAssignment> findByPurchaseRequest_RequestIdOrderByAssignedAtDesc(Long requestId);
}
