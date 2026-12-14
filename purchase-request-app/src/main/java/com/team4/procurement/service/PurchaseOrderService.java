package com.team4.procurement.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.dto.*;
import com.team4.procurement.entity.*;
import com.team4.procurement.repository.*;

@Service
public class PurchaseOrderService {
    private static final List<String> LIFECYCLE = List.of(
        "GENERATED", "PLACED", "ACKNOWLEDGED", "SHIPPED", "DELIVERED", "COMPLETED"
    );

    private final PurchaseOrderRepository poRepository;
    private final PurchaseOrderHistoryRepository historyRepository;
    private final PurchaseRequestRepository requestRepository;
    private final SupplierAssignmentRepository assignmentRepository;
    private final ApprovalRepository approvalRepository;
    private final UserRepository userRepository;

    public PurchaseOrderService(PurchaseOrderRepository poRepository,
            PurchaseOrderHistoryRepository historyRepository,
            PurchaseRequestRepository requestRepository,
            SupplierAssignmentRepository assignmentRepository,
            ApprovalRepository approvalRepository,
            UserRepository userRepository) {
        this.poRepository = poRepository;
        this.historyRepository = historyRepository;
        this.requestRepository = requestRepository;
        this.assignmentRepository = assignmentRepository;
        this.approvalRepository = approvalRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PurchaseOrderResponse generate(Long requestId, PurchaseOrderCreateRequest input,
            Authentication authentication) {
        User actor = activeUser(authentication);
        requireRole(actor, "PROCUREMENT_MANAGER", "Only the Procurement Manager can generate purchase orders");

        PurchaseRequest request = requestRepository.findByIdForUpdate(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase request not found"));

        if (!"APPROVED".equals(request.getStatus()) || !"COMPLETED".equals(request.getApprovalStage())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "A purchase order can be generated only after both approval stages are approved");
        }

        List<Approval> approvals = approvalRepository.findByRequestIdOrderByActionAtAsc(requestId);
        boolean departmentApproved = approvals.stream().anyMatch(a ->
            "DEPARTMENT_MANAGER".equals(a.getApproverRole()) && "APPROVED".equals(a.getDecision()));
        boolean procurementApproved = approvals.stream().anyMatch(a ->
            "PROCUREMENT_MANAGER".equals(a.getApproverRole()) && "APPROVED".equals(a.getDecision()));
        if (!departmentApproved || !procurementApproved) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Both approval decisions must be recorded before PO generation");
        }

        if (poRepository.findByPurchaseRequest_RequestId(requestId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A purchase order has already been generated for this request");
        }

        SupplierAssignment assignment = assignmentRepository
            .findFirstByPurchaseRequest_RequestIdAndActiveTrue(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Assign an active supplier before generating the purchase order"));

        BigDecimal total = request.getEstimatedPrice().multiply(BigDecimal.valueOf(request.getQuantity()));
        PurchaseOrder po = new PurchaseOrder();
        po.setPurchaseRequest(request);
        po.setSupplierAssignment(assignment);
        po.setTotalAmount(total);
        po.setExpectedDeliveryDate(input.expectedDeliveryDate());
        po.setNotes(clean(input.notes()));
        po.setStatus("GENERATED");
        po.setCreatedByEmail(actor.getEmail());
        po = poRepository.saveAndFlush(po);
        po.setPoNumber(String.format(Locale.ROOT, "PO-%d-%06d", Year.now().getValue(), po.getPurchaseOrderId()));
        po = poRepository.save(po);
        recordHistory(po, "GENERATED", "Purchase order generated", actor.getEmail());
        return toResponse(po);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getAll(Authentication authentication) {
        User viewer = activeUser(authentication);
        return poRepository.findAllByOrderByCreatedAtDesc().stream()
            .filter(po -> canView(viewer, po.getPurchaseRequest()))
            .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getOne(Long poId, Authentication authentication) {
        User viewer = activeUser(authentication);
        PurchaseOrder po = poRepository.findById(poId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        if (!canView(viewer, po.getPurchaseRequest())) {
            throw new AccessDeniedException("You are not allowed to view this purchase order");
        }
        return toResponse(po);
    }

    @Transactional
    public PurchaseOrderResponse updateStatus(Long poId, PurchaseOrderStatusRequest input,
            Authentication authentication) {
        User actor = activeUser(authentication);

        PurchaseOrder po = poRepository.findByIdForUpdate(poId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        String next = input.status().trim().toUpperCase(Locale.ROOT);
        int currentIndex = LIFECYCLE.indexOf(po.getStatus());
        if (currentIndex < 0 || currentIndex + 1 >= LIFECYCLE.size() ||
                !LIFECYCLE.get(currentIndex + 1).equals(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Invalid status transition. The next allowed status is " +
                (currentIndex >= 0 && currentIndex + 1 < LIFECYCLE.size()
                    ? LIFECYCLE.get(currentIndex + 1) : "none"));
        }

        // Procurement staff manage ordering and supplier events. Receipt must be
        // confirmed by the requester or their department manager.
        if ("DELIVERED".equals(next)) {
            PurchaseRequest request = po.getPurchaseRequest();
            boolean employeeOwner = "EMPLOYEE".equals(actor.getRole()) &&
                request.getRequesterEmail() != null &&
                request.getRequesterEmail().equalsIgnoreCase(actor.getEmail());
            boolean departmentManager = "DEPARTMENT_MANAGER".equals(actor.getRole()) &&
                actor.getDepartment() != null &&
                actor.getDepartment().equalsIgnoreCase(request.getDepartment());
            if (!employeeOwner && !departmentManager) {
                throw new AccessDeniedException("Only the requester or their Department Manager can confirm delivery");
            }
        } else if (!"PROCUREMENT_MANAGER".equals(actor.getRole())) {
            throw new AccessDeniedException("Only the Procurement Manager can perform this purchase order update");
        }

        LocalDateTime now = LocalDateTime.now();
        po.setStatus(next);
        switch (next) {
            case "PLACED" -> po.setOrderPlacedAt(now);
            case "ACKNOWLEDGED" -> po.setAcknowledgedAt(now);
            case "SHIPPED" -> po.setShippedAt(now);
            case "DELIVERED" -> po.setDeliveredAt(now);
            case "COMPLETED" -> po.setCompletedAt(now);
            default -> { }
        }
        po = poRepository.save(po);
        recordHistory(po, next, clean(input.comments()), actor.getEmail());
        return toResponse(po);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderHistoryResponse> getHistory(Long poId, Authentication authentication) {
        User viewer = activeUser(authentication);
        PurchaseOrder po = poRepository.findById(poId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        if (!canView(viewer, po.getPurchaseRequest())) {
            throw new AccessDeniedException("You are not allowed to view this purchase order history");
        }
        return historyRepository.findByPurchaseOrder_PurchaseOrderIdOrderByChangedAtAsc(poId).stream()
            .map(h -> new PurchaseOrderHistoryResponse(h.getHistoryId(), poId, po.getPoNumber(),
                h.getStatus(), h.getComments(), h.getChangedByEmail(), h.getChangedAt()))
            .toList();
    }

    private void recordHistory(PurchaseOrder po, String status, String comments, String email) {
        PurchaseOrderHistory history = new PurchaseOrderHistory();
        history.setPurchaseOrder(po);
        history.setStatus(status);
        history.setComments(comments);
        history.setChangedByEmail(email);
        historyRepository.save(history);
    }

    private boolean canView(User viewer, PurchaseRequest request) {
        return switch (viewer.getRole()) {
            case "ADMIN", "PROCUREMENT_MANAGER" -> true;
            case "EMPLOYEE" -> request.getRequesterEmail() != null &&
                request.getRequesterEmail().equalsIgnoreCase(viewer.getEmail());
            case "DEPARTMENT_MANAGER" -> viewer.getDepartment() != null &&
                viewer.getDepartment().equalsIgnoreCase(request.getDepartment());
            default -> false;
        };
    }

    private User activeUser(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new AccessDeniedException("Your account is not active");
        }
        return user;
    }

    private void requireRole(User user, String role, String message) {
        if (!role.equals(user.getRole())) throw new AccessDeniedException(message);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private PurchaseOrderResponse toResponse(PurchaseOrder po) {
        PurchaseRequest request = po.getPurchaseRequest();
        Supplier supplier = po.getSupplierAssignment().getSupplier();
        return new PurchaseOrderResponse(
            po.getPurchaseOrderId(), po.getPoNumber(), request.getRequestId(), request.getItemName(),
            request.getQuantity(), request.getRequesterName(), request.getDepartment(),
            supplier.getSupplierId(), supplier.getSupplierName(), supplier.getEmail(),
            po.getTotalAmount(), po.getExpectedDeliveryDate(), po.getStatus(), po.getNotes(),
            po.getCreatedByEmail(), po.getCreatedAt(), po.getOrderPlacedAt(), po.getAcknowledgedAt(),
            po.getShippedAt(), po.getDeliveredAt(), po.getCompletedAt());
    }
}
