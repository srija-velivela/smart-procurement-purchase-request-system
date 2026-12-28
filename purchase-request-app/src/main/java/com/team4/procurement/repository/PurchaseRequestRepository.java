package com.team4.procurement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.team4.procurement.entity.PurchaseRequest;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {

    List<PurchaseRequest> findByRequesterEmailIgnoreCase(String requesterEmail);

    List<PurchaseRequest> findByDepartmentIgnoreCase(String department);

    List<PurchaseRequest> findByApprovalStage(String approvalStage);

    @Query("SELECT COALESCE(MAX(p.requestNumber), 0) FROM PurchaseRequest p")
    Long findMaximumRequestNumber();

    @Query(value = "SELECT * FROM purchase_requests WHERE request_id = :requestId FOR UPDATE", nativeQuery = true)
    Optional<PurchaseRequest> findByIdForUpdate(@Param("requestId") Long requestId);
}
