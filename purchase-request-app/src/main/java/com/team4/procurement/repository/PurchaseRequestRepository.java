
package com.team4.procurement.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    @Modifying
    @Query("""
        UPDATE PurchaseRequest p
        SET p.lastReminderAt = :reminderAt,
            p.lastReminderStage = :stage
        WHERE p.requestId = :requestId
    """)
    int updateReminderTracking(
            @Param("requestId") Long requestId,
            @Param("reminderAt") LocalDateTime reminderAt,
            @Param("stage") String stage
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE PurchaseRequest p
        SET p.status = :status,
            p.approvalStage = :approvalStage,
            p.updatedAt = :updatedAt
        WHERE p.requestId = :requestId
          AND p.status = 'PENDING'
    """)
    int updateApprovalStatus(
            @Param("requestId") Long requestId,
            @Param("status") String status,
            @Param("approvalStage") String approvalStage,
            @Param("updatedAt") LocalDateTime updatedAt
    );
}
