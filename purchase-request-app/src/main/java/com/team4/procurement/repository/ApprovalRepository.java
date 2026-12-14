
package com.team4.procurement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.team4.procurement.entity.Approval;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {

    List<Approval> findByRequestIdOrderByActionAtAsc(Long requestId);

    List<Approval> findByApproverRole(String approverRole);
}
