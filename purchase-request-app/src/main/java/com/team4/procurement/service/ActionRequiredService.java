package com.team4.procurement.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.dto.ActionRequiredResponse;
import com.team4.procurement.entity.PurchaseOrder;
import com.team4.procurement.entity.PurchaseRequest;
import com.team4.procurement.entity.SupplierPayment;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.PurchaseOrderRepository;
import com.team4.procurement.repository.PurchaseRequestRepository;
import com.team4.procurement.repository.SupplierPaymentRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class ActionRequiredService {

    private final PurchaseRequestRepository requestRepository;
    private final PurchaseOrderRepository orderRepository;
    private final SupplierPaymentRepository paymentRepository;
    private final UserRepository userRepository;

    public ActionRequiredService(
            PurchaseRequestRepository requestRepository,
            PurchaseOrderRepository orderRepository,
            SupplierPaymentRepository paymentRepository,
            UserRepository userRepository) {
        this.requestRepository = requestRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ActionRequiredResponse> getMyActions(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "User account not found"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Your account is not active");
        }

        String role = upper(user.getRole());
        List<ActionRequiredResponse> actions = new ArrayList<>();

        if ("ADMIN".equals(role) || "DEPARTMENT_MANAGER".equals(role)
                || "PROCUREMENT_MANAGER".equals(role)) {
            for (PurchaseRequest request : requestRepository.findAll()) {
                addRequestAction(actions, request, user, role);
            }
        }

        if ("ADMIN".equals(role) || "PROCUREMENT_MANAGER".equals(role)
                || "SUPPLIER".equals(role)) {
            for (PurchaseOrder order : orderRepository.findAllByOrderByCreatedAtDesc()) {
                addOrderAction(actions, order, user, role);
            }
        }

        actions.sort(Comparator.comparing(
            ActionRequiredResponse::createdAt,
            Comparator.nullsLast(Comparator.reverseOrder())));
        return actions;
    }

    private void addRequestAction(
            List<ActionRequiredResponse> actions,
            PurchaseRequest request,
            User user,
            String role) {
        if (request == null) return;

        String status = upper(request.getStatus());
        String sourcing = upper(request.getSourcingStatus());
        String stage = upper(request.getApprovalStage());
        boolean pending = "PENDING".equals(status);
        boolean sourcingReview = "REVIEW_REQUIRED".equals(sourcing)
            || "BUDGET_REVIEW_REQUIRED".equals(sourcing);
        if (!pending && !sourcingReview) return;

        String page;
        String title;
        String message;
        if ("DEPARTMENT_MANAGER".equals(role)) {
            if (!pending || !"DEPARTMENT_MANAGER".equals(stage)
                    || user.getDepartment() == null
                    || !user.getDepartment().equalsIgnoreCase(request.getDepartment())) return;
            page = "Approvals";
            title = "Purchase request awaiting your approval";
            message = requestLabel(request) + " is waiting for your department's review.";
        } else if ("PROCUREMENT_MANAGER".equals(role)) {
            if (!sourcingReview && !(pending && "PROCUREMENT_MANAGER".equals(stage))) return;
            page = "Purchase Requests";
            title = sourcingReview ? "Purchase request needs sourcing review" : "Purchase request awaiting procurement action";
            message = requestLabel(request) + " requires your procurement attention.";
        } else {
            page = "Purchase Requests";
            title = sourcingReview ? "Purchase request needs sourcing review" : "Purchase request awaiting approval";
            message = requestLabel(request) + " is still awaiting action.";
        }

        LocalDateTime created = request.getUpdatedAt() != null
            ? request.getUpdatedAt() : request.getCreatedAt();
        actions.add(toAction("PR-" + request.getRequestId(), title, message,
            page, request.getRequestId(), sourcingReview ? "REVIEW REQUIRED" : "PENDING", created));
    }

    private void addOrderAction(
            List<ActionRequiredResponse> actions,
            PurchaseOrder order,
            User user,
            String role) {
        if (order == null) return;
        String status = upper(order.getStatus());
        if (status.isBlank() || List.of("COMPLETED", "REJECTED", "CANCELLED").contains(status)) return;

        boolean belongsToSupplier = "SUPPLIER".equals(role)
            && order.getSupplierAssignment() != null
            && order.getSupplierAssignment().getSupplier() != null
            && user.getSupplierId() != null
            && user.getSupplierId().equals(order.getSupplierAssignment().getSupplier().getSupplierId());
        if ("SUPPLIER".equals(role) && !belongsToSupplier) return;

        String page = "SUPPLIER".equals(role) ? "Purchase Orders" : "Purchase Orders";
        String title;
        String message;
        LocalDateTime anchor;
        String actionStatus = status.replace('_', ' ');

        switch (status) {
            case "GENERATED" -> {
                if (!"SUPPLIER".equals(role) && !"ADMIN".equals(role)) return;
                title = "Purchase order awaiting supplier acknowledgement";
                message = order.getPoNumber() + " is waiting for the supplier to accept or reject it.";
                anchor = order.getCreatedAt();
            }
            case "ACKNOWLEDGED" -> {
                SupplierPayment payment = paymentRepository
                    .findByPurchaseOrder_PurchaseOrderId(order.getPurchaseOrderId()).orElse(null);
                if (payment != null && "INITIATED".equalsIgnoreCase(payment.getStatus())) {
                    if (!"SUPPLIER".equals(role) && !"ADMIN".equals(role)) return;
                    title = "Payment receipt confirmation pending";
                    message = "Confirm receipt of payment for " + order.getPoNumber() + ".";
                    anchor = payment.getInitiatedAt();
                    actionStatus = "PAYMENT CONFIRMATION";
                } else {
                    if (!"PROCUREMENT_MANAGER".equals(role) && !"ADMIN".equals(role)) return;
                    title = "Payment initiation required";
                    message = order.getPoNumber() + " was acknowledged and is waiting for Procurement to initiate payment.";
                    anchor = order.getAcknowledgedAt();
                    actionStatus = "PAYMENT INITIATION";
                }
            }
            case "PLACED" -> {
                if (!"SUPPLIER".equals(role) && !"ADMIN".equals(role)) return;
                title = "Shipment update required";
                message = order.getPoNumber() + " is waiting for the supplier's shipment update.";
                anchor = order.getOrderPlacedAt();
            }
            case "SHIPPED" -> {
                if (!"SUPPLIER".equals(role) && !"ADMIN".equals(role)) return;
                title = "Delivery report required";
                message = order.getPoNumber() + " is waiting for the supplier's delivery report.";
                anchor = order.getShippedAt();
            }
            case "DELIVERY_REPORTED" -> {
                if (!"ADMIN".equals(role)) return;
                title = "Delivery confirmation pending";
                message = order.getPoNumber() + " is waiting for the requester to confirm receipt.";
                anchor = order.getDeliveryReportedAt();
            }
            case "DELIVERED" -> {
                if (!"PROCUREMENT_MANAGER".equals(role) && !"ADMIN".equals(role)) return;
                title = "Purchase order completion pending";
                message = order.getPoNumber() + " is waiting for Procurement to complete the order.";
                anchor = order.getDeliveredAt();
            }
            default -> { return; }
        }

        actions.add(toAction("PO-" + order.getPurchaseOrderId(), title, message,
            page, order.getPurchaseOrderId(), actionStatus,
            anchor != null ? anchor : order.getCreatedAt()));
    }

    private ActionRequiredResponse toAction(
            String key, String title, String message, String page,
            Long targetId, String status, LocalDateTime createdAt) {
        long age = createdAt == null ? 0 : Math.max(0,
            Duration.between(createdAt, LocalDateTime.now()).toDays());
        return new ActionRequiredResponse(key, title, message, page,
            targetId, status, createdAt, age);
    }

    private String requestLabel(PurchaseRequest request) {
        Long number = request.getRequestNumber() != null
            ? request.getRequestNumber() : request.getRequestId();
        return String.format(Locale.ROOT, "PR-%04d", number);
    }

    private String upper(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }
}
