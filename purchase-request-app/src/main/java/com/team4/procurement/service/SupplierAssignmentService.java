package com.team4.procurement.service;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.dto.SupplierAssignmentRequest;
import com.team4.procurement.dto.SupplierAssignmentResponse;
import com.team4.procurement.entity.*;
import com.team4.procurement.repository.*;

@Service
public class SupplierAssignmentService {
    private final SupplierAssignmentRepository assignmentRepository;
    private final PurchaseRequestRepository requestRepository;
    private final SupplierRepository supplierRepository;
    private final ApprovalRepository approvalRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    public SupplierAssignmentService(
            SupplierAssignmentRepository assignmentRepository,
            PurchaseRequestRepository requestRepository,
            SupplierRepository supplierRepository,
            ApprovalRepository approvalRepository,
            UserRepository userRepository,NotificationService notificationService) {
        this.assignmentRepository = assignmentRepository;
        this.requestRepository = requestRepository;
        this.supplierRepository = supplierRepository;
        this.approvalRepository = approvalRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public SupplierAssignmentResponse assignSupplier(
            Long requestId,
            SupplierAssignmentRequest input,
            Authentication authentication) {

        User actor = getActiveUser(authentication);
        if (!"PROCUREMENT_MANAGER".equals(actor.getRole())) {
            throw new AccessDeniedException("Only the Procurement Manager can assign suppliers");
        }

        // Lock the request row so two concurrent assignments cannot both pass the checks.
        PurchaseRequest request = requestRepository.findByIdForUpdate(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase request not found"));

        if (!"APPROVED".equals(request.getStatus()) ||
                !"COMPLETED".equals(request.getApprovalStage())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "A supplier can be assigned only after both approval stages are approved");
        }

        List<Approval> approvals =
            approvalRepository.findByRequestIdOrderByActionAtAsc(requestId);
        boolean departmentApproved = approvals.stream().anyMatch(a ->
            "DEPARTMENT_MANAGER".equals(a.getApproverRole()) &&
            "APPROVED".equals(a.getDecision()));
        boolean procurementApproved = approvals.stream().anyMatch(a ->
            "PROCUREMENT_MANAGER".equals(a.getApproverRole()) &&
            "APPROVED".equals(a.getDecision()));

        if (!departmentApproved || !procurementApproved) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Both Department Manager and Procurement Manager approvals must be recorded before supplier assignment");
        }

        if (assignmentRepository.findFirstByPurchaseRequest_RequestIdAndActiveTrue(requestId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A supplier is already assigned to this request");
        }

        Supplier supplier = supplierRepository.findById(input.supplierId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));

        if (!"ACTIVE".equalsIgnoreCase(supplier.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only active suppliers can be assigned");
        }

        SupplierAssignment assignment = new SupplierAssignment();
        assignment.setPurchaseRequest(request);
        assignment.setSupplier(supplier);
        assignment.setAssignedByEmail(actor.getEmail());
        assignment.setAssignedByName(actor.getFullName());

        SupplierAssignment savedAssignment =
        assignmentRepository.save(assignment);

        notificationService.notifyEmail(
                request.getRequesterEmail(),
                "Supplier assigned",
                "A supplier has been selected for your purchase request PR-" +
                        String.format(java.util.Locale.ROOT, "%04d", request.getRequestNumber()) + ".",
                "SUPPLIER",
                "TRACK_REQUESTS",
                request.getRequestId()
        );

        notificationService.notifyDepartmentManagers(
                request.getDepartment(),
                "Supplier assigned",
                "A supplier has been selected for purchase request PR-" +
                        String.format(java.util.Locale.ROOT, "%04d", request.getRequestNumber()) + ".",
                "SUPPLIER",
                "DEPARTMENT_REQUESTS",
                request.getRequestId()
        );
        notificationService.notifyAllAdmins(
                "Supplier assigned",
                "Supplier " + supplier.getSupplierName() +
                        " was selected for purchase request PR-" +
                        String.format(java.util.Locale.ROOT, "%04d", request.getRequestNumber()) +
                        " from " + request.getDepartment() + ".",
                "SUPPLIER",
                "PURCHASE_REQUESTS",
                request.getRequestId()
        );
        return toResponse(savedAssignment);
    }

    @Transactional(readOnly = true)
    public List<SupplierAssignmentResponse> getAssignmentHistory(
            Long requestId, Authentication authentication) {
        User viewer = getActiveUser(authentication);
        PurchaseRequest request = requestRepository.findById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase request not found"));

        boolean allowed = switch (viewer.getRole()) {
            case "ADMIN" -> true;
            case "PROCUREMENT_MANAGER" ->
                "PROCUREMENT_MANAGER".equals(request.getApprovalStage()) ||
                ("COMPLETED".equals(request.getApprovalStage()) &&
                    approvalRepository.findByRequestIdOrderByActionAtAsc(requestId)
                        .stream().anyMatch(a ->
                            "PROCUREMENT_MANAGER".equals(a.getApproverRole())));
            case "EMPLOYEE" -> request.getRequesterEmail() != null &&
                request.getRequesterEmail().equalsIgnoreCase(viewer.getEmail());
            case "DEPARTMENT_MANAGER" -> viewer.getDepartment() != null &&
                viewer.getDepartment().equalsIgnoreCase(request.getDepartment());
            default -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException("You are not allowed to view this supplier assignment history");
        }

        return assignmentRepository
            .findByPurchaseRequest_RequestIdOrderByAssignedAtDesc(requestId)
            .stream().map(this::toResponse).toList();
    }

    private User getActiveUser(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new AccessDeniedException("Your account is not active");
        }
        return user;
    }

    private SupplierAssignmentResponse toResponse(SupplierAssignment a) {
        return new SupplierAssignmentResponse(
            a.getAssignmentId(),
            a.getPurchaseRequest().getRequestId(),
            a.getSupplier().getSupplierId(),
            a.getSupplier().getSupplierName(),
            a.getSupplier().getEmail(),
            a.getAssignedByEmail(),
            a.getAssignedByName(),
            a.getAssignedAt(),
            a.isActive()
        );
    }
}
