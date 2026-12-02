
package com.team4.procurement.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.team4.procurement.dto.ApprovalDecisionRequest;
import com.team4.procurement.entity.Approval;
import com.team4.procurement.service.ApprovalService;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {

    private final ApprovalService service;

    public ApprovalController(ApprovalService service) {
        this.service = service;
    }

    @PostMapping("/{requestId}/decision")
    public Approval processDecision(
            @PathVariable Long requestId,
            @Valid @RequestBody ApprovalDecisionRequest decisionRequest,
            Authentication authentication) {

        return service.processDecision(
                requestId, decisionRequest, authentication);
    }

    @GetMapping("/{requestId}")
    public List<Approval> getApprovalHistory(
            @PathVariable Long requestId,
            Authentication authentication) {

        return service.getApprovalHistory(requestId, authentication);
    }
}
