
package com.team4.procurement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.PurchaseRequest;

public interface PurchaseRequestRepository
        extends JpaRepository<PurchaseRequest, Long> {

    List<PurchaseRequest> findByRequesterEmailIgnoreCase(String requesterEmail);

    List<PurchaseRequest> findByDepartmentIgnoreCase(String department);

    List<PurchaseRequest> findByApprovalStage(String approvalStage);
}
