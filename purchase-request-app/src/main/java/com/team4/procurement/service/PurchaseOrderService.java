package com.team4.procurement.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Locale;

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
        "GENERATED", "ACKNOWLEDGED", "PLACED", "SHIPPED", "DELIVERY_REPORTED", "DELIVERED", "COMPLETED"
    );

    private final PurchaseOrderRepository poRepository;
    private final PurchaseOrderHistoryRepository historyRepository;
    private final PurchaseRequestRepository requestRepository;
    private final SupplierAssignmentRepository assignmentRepository;
    private final ApprovalRepository approvalRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AutomaticProcurementService automaticProcurementService;
    private final SupplierPaymentRepository paymentRepository;
    private final ProcurementBudgetService budgetService;
    private final SupplierProductRepository supplierProductRepository;

    public PurchaseOrderService(PurchaseOrderRepository poRepository,
            PurchaseOrderHistoryRepository historyRepository,
            PurchaseRequestRepository requestRepository,
            SupplierAssignmentRepository assignmentRepository,
            ApprovalRepository approvalRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AutomaticProcurementService automaticProcurementService,
            SupplierPaymentRepository paymentRepository,
            ProcurementBudgetService budgetService,
            SupplierProductRepository supplierProductRepository) {
        this.poRepository = poRepository;
        this.historyRepository = historyRepository;
        this.requestRepository = requestRepository;
        this.assignmentRepository = assignmentRepository;
        this.approvalRepository = approvalRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.automaticProcurementService = automaticProcurementService;
        this.paymentRepository = paymentRepository;
        this.budgetService = budgetService;
        this.supplierProductRepository = supplierProductRepository;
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

        SupplierProduct catalogueCandidate = supplierProductRepository.findAll().stream()
            .filter(p -> p.getSupplier() != null
                && p.getSupplier().getSupplierId().equals(
                    assignment.getSupplier().getSupplierId()))
            .filter(SupplierProduct::isActive)
            .filter(p -> p.getAvailableQuantity() != null
                && p.getAvailableQuantity() >= request.getQuantity())
            .filter(p -> p.getUnitPrice() != null
                && p.getUnitPrice().signum() > 0)
            .filter(p -> p.getProductName() != null
                && request.getItemName() != null
                && p.getProductName().trim().equalsIgnoreCase(
                    request.getItemName().trim()))
            .filter(p -> p.getCategory() != null
                && request.getCategory() != null
                && p.getCategory().trim().equalsIgnoreCase(
                    request.getCategory().trim()))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The assigned supplier does not have an active matching catalogue product with sufficient stock. Update the supplier catalogue or assign an eligible supplier before generating the PO."));

        SupplierProduct catalogueProduct = supplierProductRepository.findByIdForUpdate(catalogueCandidate.getProductId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Supplier catalogue product is no longer available."));
        if (!catalogueProduct.isActive() || catalogueProduct.getAvailableQuantity() == null
                || catalogueProduct.getAvailableQuantity() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Supplier stock changed before the PO could be generated. Refresh the supplier catalogue and try again.");
        }

        if (!"ACTIVE".equalsIgnoreCase(catalogueProduct.getSupplier().getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "The assigned supplier is not active and cannot receive a purchase order");
        }

        BigDecimal total = catalogueProduct.getUnitPrice()
            .multiply(BigDecimal.valueOf(request.getQuantity()));
        if (!budgetService.canReserve(total)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The procurement budget is not configured or does not have sufficient remaining funds. Ask Admin to review the budget.");
        }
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

        // Reserve the catalogue stock only after the PO is persisted; the
        // surrounding transaction rolls both changes back if any later step fails.
        catalogueProduct.setAvailableQuantity(
            catalogueProduct.getAvailableQuantity() - request.getQuantity());
        supplierProductRepository.saveAndFlush(catalogueProduct);
        notificationService.notifyAllAdmins(
            "Supplier stock reserved",
            catalogueProduct.getProductName() + " stock at " + catalogueProduct.getSupplier().getSupplierName()
                + " decreased by " + request.getQuantity() + " units for PO " + po.getPoNumber()
                + ". Remaining stock: " + catalogueProduct.getAvailableQuantity() + ".",
            "STOCK", "SUPPLIERS", catalogueProduct.getSupplier().getSupplierId());

        recordHistory(po, "GENERATED", "Purchase order generated using the assigned supplier's catalogue price", actor.getEmail());
        User supplierUser = userRepository.findBySupplierId(assignment.getSupplier().getSupplierId()).orElse(null);
        if (supplierUser != null) {
            notificationService.notifyUser(supplierUser.getUserId(), "New purchase order waiting",
                "Purchase order " + po.getPoNumber() + " for " + request.getItemName() +
                    " (Request PR-" + String.format(Locale.ROOT, "%04d", request.getRequestNumber()) + ") is waiting for your response.",
                "PURCHASE_ORDER", "SUPPLIER_ORDERS", po.getPurchaseOrderId());
        }
        notificationService.notifyEmail(
            request.getRequesterEmail(),
            "Purchase order generated",
            "Purchase order " + po.getPoNumber() + " is available for request PR-" +
                String.format(Locale.ROOT, "%04d", request.getRequestNumber()) + ".",
            "PURCHASE_ORDER",
            "TRACK_REQUESTS",
            request.getRequestId()
        );

        notificationService.notifyDepartmentManagers(
            request.getDepartment(),
            "Purchase order generated",
            "Purchase order " + po.getPoNumber() + " is available for request PR-" +
                String.format(Locale.ROOT, "%04d", request.getRequestNumber()) + ".",
            "PURCHASE_ORDER",
            "DEPARTMENT_REQUESTS",
            request.getRequestId()
        );
        notificationService.notifyAllAdmins(
            "Purchase order generated",
            "Purchase order " + po.getPoNumber() +
                " was generated for request PR-" +
                String.format(Locale.ROOT, "%04d", request.getRequestNumber()) +
                " from " + request.getDepartment() + ".",
            "PURCHASE_ORDER",
            "PURCHASE_ORDERS",
            request.getRequestId()
        );
        return toResponse(po);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getAll(Authentication authentication) {
        User viewer = activeUser(authentication);
        return poRepository.findAllByOrderByCreatedAtDesc().stream()
            .filter(po -> canViewPO(viewer, po))
            .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getOne(Long poId, Authentication authentication) {
        User viewer = activeUser(authentication);
        PurchaseOrder po = poRepository.findById(poId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        if (!canViewPO(viewer, po)) {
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
        String current = po.getStatus();
        boolean supplierOwner = "SUPPLIER".equals(actor.getRole()) && actor.getSupplierId() != null &&
            actor.getSupplierId().equals(po.getSupplierAssignment().getSupplier().getSupplierId());

        if ("REJECTED".equals(next)) {
            boolean legacyUnacknowledged = "PLACED".equals(current) && paymentRepository.findByPurchaseOrder_PurchaseOrderId(poId).isEmpty();
            if (!supplierOwner || !("GENERATED".equals(current) || legacyUnacknowledged))
                throw new AccessDeniedException("Only the assigned supplier can reject a purchase order awaiting acknowledgement");
            if (input.comments() == null || input.comments().isBlank())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection reason is required");
        } else {
            int currentIndex = LIFECYCLE.indexOf(current);
            if (currentIndex < 0 || currentIndex + 1 >= LIFECYCLE.size() || !LIFECYCLE.get(currentIndex + 1).equals(next)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid status transition. The next allowed status is " +
                    (currentIndex >= 0 && currentIndex + 1 < LIFECYCLE.size() ? LIFECYCLE.get(currentIndex + 1) : "none"));
            }
            if ("ACKNOWLEDGED".equals(next) || "SHIPPED".equals(next) || "DELIVERY_REPORTED".equals(next)) {
                if (!supplierOwner) throw new AccessDeniedException("Only the assigned supplier can update this purchase order");
                if ("SHIPPED".equals(next)) {
                    var payment = paymentRepository.findByPurchaseOrder_PurchaseOrderId(poId);
                    if (payment.isPresent() && !"CONFIRMED".equals(payment.get().getStatus()))
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier payment must be confirmed before shipment");
                }
            } else if ("PLACED".equals(next)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The PO is placed automatically after the supplier confirms payment");
            } else if ("DELIVERED".equals(next)) {
                PurchaseRequest request = po.getPurchaseRequest();
                boolean employeeOwner = "EMPLOYEE".equals(actor.getRole()) && request.getRequesterEmail() != null &&
                    request.getRequesterEmail().equalsIgnoreCase(actor.getEmail());
                if (!employeeOwner)
                    throw new AccessDeniedException("Only the employee who requested this purchase can confirm receipt");
            } else if (!"PROCUREMENT_MANAGER".equals(actor.getRole())) {
                throw new AccessDeniedException("Only the Procurement Manager can perform this purchase order update");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        po.setStatus(next);
        switch (next) {
            case "PLACED" -> po.setOrderPlacedAt(now);
            case "ACKNOWLEDGED" -> po.setAcknowledgedAt(now);
            case "SHIPPED" -> po.setShippedAt(now);
            case "DELIVERY_REPORTED" -> po.setDeliveryReportedAt(now);
            case "DELIVERED" -> po.setDeliveredAt(now);
            case "COMPLETED" -> po.setCompletedAt(now);
            default -> { }
        }
        po = poRepository.save(po);
        recordHistory(po, next, clean(input.comments()), actor.getEmail());
        boolean automaticallyReassigned = false;
        if ("REJECTED".equals(next)) {
            automaticallyReassigned = automaticProcurementService.tryNextSupplier(po, input.comments());
        }
        PurchaseRequest request = po.getPurchaseRequest();
        String message = (automaticallyReassigned
            ? "Purchase order " + po.getPoNumber() + " was rejected by the previous supplier. A new supplier has been selected."
            : "Purchase order " + po.getPoNumber() + " is now " + next.toLowerCase(Locale.ROOT).replace('_', ' ')) +
            " (Request PR-" + String.format(Locale.ROOT, "%04d", request.getRequestNumber()) + ").";

        // Do not send a second generic rejection notification to PMs.
        // tryNextSupplier() sends either the simple supplier-assigned update
        // or the no-eligible-supplier escalation.
        if (("SUPPLIER".equals(actor.getRole()) && !"REJECTED".equals(next))
                || "DELIVERED".equals(next)) {
            notificationService.notifyAllProcurementManagers("Purchase order " + next.toLowerCase(Locale.ROOT), message,
                "PURCHASE_ORDER", "PROCUREMENT_ORDERS", request.getRequestId());
        }

        // Keep requester and department stakeholders informed about supplier progress.
        if ("SUPPLIER".equals(actor.getRole()) || "DELIVERY_REPORTED".equals(next) || "REJECTED".equals(next)) {
            notificationService.notifyEmail(request.getRequesterEmail(), "Purchase order updated", message,
                "PURCHASE_ORDER", "TRACK_REQUESTS", request.getRequestId());
            notificationService.notifyDepartmentManagers(request.getDepartment(), "Purchase order updated", message,
                "PURCHASE_ORDER", "DEPARTMENT_REQUESTS", request.getRequestId());
        }
        if ("COMPLETED".equals(next)) {
            String completedMessage = "Purchase order " + po.getPoNumber() +
                " has been completed by the Procurement Manager.";
            notificationService.notifyEmail(request.getRequesterEmail(), "Purchase order completed", completedMessage,
                "PURCHASE_ORDER", "TRACK_REQUESTS", request.getRequestId());
            notificationService.notifyDepartmentManagers(request.getDepartment(), "Purchase order completed", completedMessage,
                "PURCHASE_ORDER", "DEPARTMENT_REQUESTS", request.getRequestId());
        }
        notificationService.notifyAllAdmins(
            automaticallyReassigned ? "Supplier updated for purchase order" : "Purchase order " + next.toLowerCase(Locale.ROOT),
            message,
            "PURCHASE_ORDER", "PURCHASE_ORDERS", request.getRequestId());
        return toResponse(po);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderHistoryResponse> getHistory(Long poId, Authentication authentication) {
        User viewer = activeUser(authentication);
        PurchaseOrder po = poRepository.findById(poId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        if (!canViewPO(viewer, po)) {
            throw new AccessDeniedException("You are not allowed to view this purchase order history");
        }
        return historyRepository.findByPurchaseOrder_PurchaseOrderIdOrderByChangedAtAsc(poId).stream()
            .map(h -> {
                String email = h.getChangedByEmail();
                User actor = email == null || "SYSTEM".equalsIgnoreCase(email)
                    ? null : userRepository.findByEmail(email).orElse(null);
                String actorName = actor == null
                    ? ("SYSTEM".equalsIgnoreCase(email) ? "System" : email)
                    : actor.getFullName();
                String actorRole = actor == null
                    ? ("SYSTEM".equalsIgnoreCase(email) ? "SYSTEM" : "UNKNOWN")
                    : actor.getRole();
                return new PurchaseOrderHistoryResponse(h.getHistoryId(), poId, po.getPoNumber(),
                    h.getStatus(), h.getComments(), email, actorName, actorRole, h.getChangedAt());
            }).toList();
    }

    private void recordHistory(PurchaseOrder po, String status, String comments, String email) {
        PurchaseOrderHistory history = new PurchaseOrderHistory();
        history.setPurchaseOrder(po);
        history.setStatus(status);
        history.setComments(comments);
        history.setChangedByEmail(email);
        historyRepository.save(history);
    }

    private boolean canViewPO(User viewer, PurchaseOrder po) {
        PurchaseRequest request = po.getPurchaseRequest();
        return switch (viewer.getRole()) {
            case "ADMIN", "PROCUREMENT_MANAGER" -> true;
            case "SUPPLIER" -> viewer.getSupplierId() != null &&
                viewer.getSupplierId().equals(po.getSupplierAssignment().getSupplier().getSupplierId());
            case "EMPLOYEE" -> request.getRequesterEmail() != null && request.getRequesterEmail().equalsIgnoreCase(viewer.getEmail());
            case "DEPARTMENT_MANAGER" -> viewer.getDepartment() != null && viewer.getDepartment().equalsIgnoreCase(request.getDepartment());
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
            po.getPurchaseOrderId(),
            po.getPoNumber(),
            request.getRequestId(),
            request.getRequestNumber(),
            request.getItemName(),
            request.getQuantity(),
            request.getRequesterName(),
            request.getDepartment(),
            supplier.getSupplierId(),
            supplier.getSupplierName(),
            supplier.getEmail(),
            po.getTotalAmount(),
            po.getExpectedDeliveryDate(),
            po.getStatus(),
            po.getNotes(),
            po.getCreatedByEmail(),
            po.getCreatedAt(),
            po.getOrderPlacedAt(),
            po.getAcknowledgedAt(),
            po.getShippedAt(),
            po.getDeliveryReportedAt(),
            po.getDeliveredAt(),
            po.getCompletedAt(),
            paymentRepository.findByPurchaseOrder_PurchaseOrderId(po.getPurchaseOrderId()).map(SupplierPayment::getStatus).orElse("NOT_INITIATED"),
            paymentRepository.findByPurchaseOrder_PurchaseOrderId(po.getPurchaseOrderId()).map(SupplierPayment::getTransactionReference).orElse(null),
            paymentRepository.findByPurchaseOrder_PurchaseOrderId(po.getPurchaseOrderId()).map(SupplierPayment::getInitiatedAt).orElse(null),
            paymentRepository.findByPurchaseOrder_PurchaseOrderId(po.getPurchaseOrderId()).map(SupplierPayment::getConfirmedAt).orElse(null)
        );
    }
}