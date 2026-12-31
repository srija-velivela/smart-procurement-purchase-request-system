package com.team4.procurement.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.entity.Approval;
import com.team4.procurement.entity.PurchaseOrder;
import com.team4.procurement.entity.PurchaseOrderHistory;
import com.team4.procurement.entity.PurchaseRequest;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.entity.SupplierAssignment;
import com.team4.procurement.entity.SupplierProduct;
import com.team4.procurement.entity.SupplierProductReview;
import com.team4.procurement.repository.ApprovalRepository;
import com.team4.procurement.repository.PurchaseOrderHistoryRepository;
import com.team4.procurement.repository.PurchaseOrderRepository;
import com.team4.procurement.repository.PurchaseRequestRepository;
import com.team4.procurement.repository.SupplierAssignmentRepository;
import com.team4.procurement.repository.SupplierProductRepository;
import com.team4.procurement.repository.SupplierProductReviewRepository;
import com.team4.procurement.repository.UserRepository;

/** Automatically sources an approved request and creates a PO awaiting supplier acknowledgement. */
@Service
public class AutomaticProcurementService {

    private final SupplierProductRepository productRepository;
    private final SupplierProductReviewRepository reviewRepository;
    private final PurchaseOrderRepository poRepository;
    private final PurchaseOrderHistoryRepository historyRepository;
    private final SupplierAssignmentRepository assignmentRepository;
    private final PurchaseRequestRepository requestRepository;
    private final ApprovalRepository approvalRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ProcurementBudgetService budgetService;

    public AutomaticProcurementService(
            SupplierProductRepository productRepository,
            SupplierProductReviewRepository reviewRepository,
            PurchaseOrderRepository poRepository,
            PurchaseOrderHistoryRepository historyRepository,
            SupplierAssignmentRepository assignmentRepository,
            PurchaseRequestRepository requestRepository,
            ApprovalRepository approvalRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            ProcurementBudgetService budgetService) {

        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.poRepository = poRepository;
        this.historyRepository = historyRepository;
        this.assignmentRepository = assignmentRepository;
        this.requestRepository = requestRepository;
        this.approvalRepository = approvalRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.budgetService = budgetService;
    }

    @Transactional
    public void retryBudgetBlockedRequests(String triggeredByEmail) {
        requestRepository.findAll().stream()
            .filter(r -> "APPROVED".equalsIgnoreCase(r.getStatus()))
            .filter(r -> "BUDGET_REVIEW_REQUIRED".equalsIgnoreCase(r.getSourcingStatus()))
            .forEach(r -> sourceAndCreateOrder(r.getRequestId(), triggeredByEmail));
    }

    @Transactional
    public void sourceAndCreateOrder(Long requestId, String triggeredByEmail) {

        PurchaseRequest request = requestRepository.findByIdForUpdate(requestId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Purchase request not found"));

        if (!"APPROVED".equalsIgnoreCase(request.getStatus())
                || !"COMPLETED".equalsIgnoreCase(request.getApprovalStage())) {
            return;
        }

        List<Approval> approvals =
            approvalRepository.findByRequestIdOrderByActionAtAsc(requestId);

        boolean departmentApproved = approvals.stream().anyMatch(a ->
            "DEPARTMENT_MANAGER".equals(a.getApproverRole())
                && "APPROVED".equals(a.getDecision()));

        boolean procurementApproved = approvals.stream().anyMatch(a ->
            "PROCUREMENT_MANAGER".equals(a.getApproverRole())
                && "APPROVED".equals(a.getDecision()));

        if (!departmentApproved || !procurementApproved) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Both approval decisions must be recorded before supplier selection");
        }

        if (poRepository.findByPurchaseRequest_RequestId(requestId).isPresent()) {
            return;
        }

        SupplierProduct selected = selectBestProduct(request, Set.of());

        if (selected == null) {
            boolean deadlineBlocked =
                hasCatalogueMatchIgnoringDeadline(request, Set.of());

            request.setSourcingStatus("REVIEW_REQUIRED");
            requestRepository.save(request);
            notifyNoSupplierFound(request, deadlineBlocked);
            return;
        }

        BigDecimal proposedTotal = selected.getUnitPrice()
            .multiply(BigDecimal.valueOf(request.getQuantity()));

        if (!budgetService.canReserve(proposedTotal)) {
            request.setSourcingStatus("BUDGET_REVIEW_REQUIRED");
            requestRepository.save(request);

            String budgetMessage =
                "Approved request PR-" +
                String.format(Locale.ROOT, "%04d", request.getRequestNumber()) +
                " requires ₹" + proposedTotal +
                " but the configured procurement budget is unavailable or insufficient. Please review the budget.";

            notificationService.notifyAllAdmins(
                "Procurement budget review required",
                budgetMessage,
                "BUDGET", "DASHBOARD", request.getRequestId());

            notifyAllProcurementManagers(
                "Procurement budget review required",
                budgetMessage,
                request.getRequestId());

            return;
        }

        request.setSourcingStatus("AUTO_ASSIGNED");
        requestRepository.save(request);

        SupplierAssignment assignment =
            createAssignment(request, selected.getSupplier(), triggeredByEmail);

        PurchaseOrder po = new PurchaseOrder();
        po.setPurchaseRequest(request);
        po.setSupplierAssignment(assignment);
        po.setTotalAmount(proposedTotal);

        LocalDate estimatedArrival =
            LocalDate.now().plusDays(selected.getEstimatedDeliveryDays());

        po.setExpectedDeliveryDate(estimatedArrival);

        po.setNotes("Sourced from the supplier product catalogue. " +
            (request.getRequiredDeliveryDate() == null
                ? ""
                : "Requester required delivery date: " +
                    request.getRequiredDeliveryDate() + "."));

        po.setCreatedByEmail("SYSTEM");
        po.setStatus("GENERATED");

        po = poRepository.saveAndFlush(po);

        po.setPoNumber(String.format(
            Locale.ROOT,
            "PO-%d-%06d",
            Year.now().getValue(),
            po.getPurchaseOrderId()));

        po = poRepository.saveAndFlush(po);

        reserveStock(selected, request.getQuantity());
        notificationService.notifyAllAdmins(
            "Supplier stock reserved",
            selected.getProductName() + " stock at " + selected.getSupplier().getSupplierName()
                + " decreased by " + request.getQuantity() + " units for PO " + po.getPoNumber() + ".",
            "STOCK", "SUPPLIERS", selected.getSupplier().getSupplierId());

        recordHistory(
            po,
            "GENERATED",
            "Purchase order generated and sent to the selected supplier for acknowledgement.",
            "SYSTEM");

        notifySupplier(selected.getSupplier(), request, po);
        notifyRequestStakeholders(request, po, selected.getSupplier());
    }

    /** Called after an assigned supplier rejects a generated PO awaiting acknowledgement. */
    @Transactional
    public boolean tryNextSupplier(PurchaseOrder po, String rejectionReason) {

        PurchaseRequest request = po.getPurchaseRequest();

        Set<Long> excludedSupplierIds = new HashSet<>();

        assignmentRepository
            .findByPurchaseRequest_RequestIdOrderByAssignedAtDesc(request.getRequestId())
            .forEach(a -> excludedSupplierIds.add(a.getSupplier().getSupplierId()));

        SupplierAssignment previous = po.getSupplierAssignment();
        SupplierProduct next = selectBestProduct(request, excludedSupplierIds);

        if (next == null) {
            restoreReservedStock(previous.getSupplier(), request);
            request.setSourcingStatus("REVIEW_REQUIRED");
            requestRepository.save(request);

            notifyAllProcurementManagers(
                "No supplier matching the request requirements is available",
                "Purchase order " + po.getPoNumber() +
                    " for request PR-" +
                    String.format(Locale.ROOT, "%04d", request.getRequestNumber()) +
                    " was rejected. No other active supplier currently meets the product, stock, price and delivery requirements. Please review and arrange sourcing manually.",
                request.getRequestId());

            return false;
        }

        restoreReservedStock(previous.getSupplier(), request);

        BigDecimal replacementTotal = next.getUnitPrice()
            .multiply(BigDecimal.valueOf(request.getQuantity()));
        BigDecimal increase = replacementTotal.subtract(po.getTotalAmount());
        if (increase.signum() > 0 && !budgetService.canReserve(increase)) {
            request.setSourcingStatus("BUDGET_REVIEW_REQUIRED");
            requestRepository.save(request);
            notifyAllProcurementManagers(
                "Replacement supplier requires budget review",
                "Supplier " + next.getSupplier().getSupplierName() +
                    " is available for PO " + po.getPoNumber() +
                    ", but its catalogue price increases the PO total to ₹" +
                    replacementTotal +
                    ". The additional amount cannot be covered by the remaining procurement budget. Please review the budget before proceeding.",
                request.getRequestId());
            notificationService.notifyAllAdmins(
                "Replacement supplier requires budget review",
                "PO " + po.getPoNumber() +
                    " requires an additional ₹" + increase +
                    " to use the next eligible supplier. Please review the procurement budget.",
                "BUDGET", "DASHBOARD", request.getRequestId());
            return false;
        }

        reserveStock(next, request.getQuantity());
        notificationService.notifyAllAdmins(
            "Replacement supplier stock reserved",
            next.getProductName() + " stock at " + next.getSupplier().getSupplierName()
                + " decreased by " + request.getQuantity() + " units for replacement PO " + po.getPoNumber() + ".",
            "STOCK", "SUPPLIERS", next.getSupplier().getSupplierId());

        previous.setActive(false);
        assignmentRepository.save(previous);

        SupplierAssignment replacement =
            createAssignment(request, next.getSupplier(), "SYSTEM");

        po.setSupplierAssignment(replacement);
        po.setTotalAmount(replacementTotal);
        po.setStatus("GENERATED");

        po.setExpectedDeliveryDate(
            LocalDate.now().plusDays(next.getEstimatedDeliveryDays()));

        request.setSourcingStatus("AUTO_ASSIGNED");
        requestRepository.save(request);

        po.setOrderPlacedAt(null);
        po.setAcknowledgedAt(null);
        po.setShippedAt(null);
        po.setDeliveryReportedAt(null);
        po.setDeliveredAt(null);
        po.setCompletedAt(null);

        po.setNotes(
            "Supplier changed after the previous supplier declined. Previous rejection: " +
                safe(rejectionReason));

        poRepository.save(po);

        recordHistory(
            po,
            "GENERATED",
            "Supplier changed to " + next.getSupplier().getSupplierName() +
                " after the previous supplier declined the order. Awaiting acknowledgement.",
            "SYSTEM");

        notifySupplier(next.getSupplier(), request, po);

        notifyAllProcurementManagers(
            "Supplier assigned",
            "PO " + po.getPoNumber() + " is now assigned to " +
                next.getSupplier().getSupplierName() + ".",
            request.getRequestId());

        return true;
    }

    /**
     * Selects the lowest-priced eligible catalogue offer first.
     * Delivery speed, supplier reliability and product reviews are used only
     * when the preceding criterion is tied. A supplier without review history
     * is not penalised: ratings are considered only when every remaining
     * tied supplier has at least one review for this product.
     */
    private SupplierProduct selectBestProduct(
            PurchaseRequest request,
            Set<Long> excludedSupplierIds) {

        List<SupplierProduct> eligible = productRepository.findAll().stream()
            .filter(SupplierProduct::isActive)
            .filter(p -> p.getSupplier() != null
                && "ACTIVE".equalsIgnoreCase(p.getSupplier().getStatus()))
            .filter(p -> !excludedSupplierIds.contains(
                p.getSupplier().getSupplierId()))
            .filter(p -> p.getAvailableQuantity() != null
                && p.getAvailableQuantity() >= request.getQuantity())
            .filter(p -> p.getUnitPrice() != null
                && p.getUnitPrice().signum() > 0)
            .filter(p -> p.getEstimatedDeliveryDays() != null
                && p.getEstimatedDeliveryDays() > 0)
            .filter(p -> same(p.getProductName(), request.getItemName()))
            .filter(p -> same(p.getCategory(), request.getCategory()))
            .filter(p -> request.getRequiredDeliveryDate() == null
                || !LocalDate.now()
                    .plusDays(p.getEstimatedDeliveryDays())
                    .isAfter(request.getRequiredDeliveryDate()))
            .toList();

        if (eligible.isEmpty()) {
            return null;
        }

        // 1. Always choose the lowest catalogue unit price.
        BigDecimal lowestPrice = eligible.stream()
            .map(SupplierProduct::getUnitPrice)
            .min(BigDecimal::compareTo)
            .orElseThrow();

        List<SupplierProduct> contenders = eligible.stream()
            .filter(p -> p.getUnitPrice().compareTo(lowestPrice) == 0)
            .toList();

        // 2. If prices tie, prefer the faster delivery estimate.
        int fastestDays = contenders.stream()
            .mapToInt(SupplierProduct::getEstimatedDeliveryDays)
            .min()
            .orElseThrow();

        contenders = contenders.stream()
            .filter(p -> p.getEstimatedDeliveryDays() == fastestDays)
            .toList();

        // 3. If price and delivery both tie, use reliability only when every
        // contender has historical supplier decisions. Unknown history is
        // therefore not treated as a poor reliability score.
        List<PurchaseOrder> allOrders = poRepository.findAll();
        boolean allHaveOrderHistory = contenders.stream()
            .allMatch(p -> hasSupplierDecisionHistory(p, allOrders));

        if (allHaveOrderHistory && contenders.size() > 1) {
            double bestReliability = contenders.stream()
                .mapToDouble(p -> supplierReliability(p, allOrders))
                .max()
                .orElse(0.0);

            contenders = contenders.stream()
                .filter(p -> Double.compare(
                    supplierReliability(p, allOrders), bestReliability) == 0)
                .toList();
        }

        // 4. Product ratings are the final tie-breaker, and only when every
        // remaining contender has at least one review for this product.
        if (contenders.size() > 1) {
            List<SupplierProductReview> allReviews = reviewRepository.findAll();
            boolean allHaveReviews = contenders.stream()
                .allMatch(p -> productReviewCount(p, allReviews) > 0);

            if (allHaveReviews) {
                double bestRating = contenders.stream()
                    .mapToDouble(p -> productAverageRating(p, allReviews))
                    .max()
                    .orElse(0.0);

                contenders = contenders.stream()
                    .filter(p -> Double.compare(
                        productAverageRating(p, allReviews), bestRating) == 0)
                    .toList();
            }
        }

        // Stable final tie-breaker so the result does not depend on DB row order.
        return contenders.stream()
            .min(Comparator.comparing(
                p -> p.getSupplier().getSupplierId()))
            .orElseThrow();
    }

    private boolean hasSupplierDecisionHistory(
            SupplierProduct product,
            List<PurchaseOrder> allOrders) {
        return allOrders.stream()
            .filter(po -> po.getSupplierAssignment() != null
                && po.getSupplierAssignment().getSupplier() != null)
            .filter(po -> po.getSupplierAssignment().getSupplier()
                .getSupplierId().equals(product.getSupplier().getSupplierId()))
            .anyMatch(po -> List.of(
                "ACKNOWLEDGED", "SHIPPED", "DELIVERY_REPORTED",
                "DELIVERED", "COMPLETED", "REJECTED"
            ).contains(po.getStatus().toUpperCase(Locale.ROOT)));
    }

    private double supplierReliability(
            SupplierProduct product,
            List<PurchaseOrder> allOrders) {
        List<PurchaseOrder> decidedOrders = allOrders.stream()
            .filter(po -> po.getSupplierAssignment() != null
                && po.getSupplierAssignment().getSupplier() != null)
            .filter(po -> po.getSupplierAssignment().getSupplier()
                .getSupplierId().equals(product.getSupplier().getSupplierId()))
            .filter(po -> List.of(
                "ACKNOWLEDGED", "SHIPPED", "DELIVERY_REPORTED",
                "DELIVERED", "COMPLETED", "REJECTED"
            ).contains(po.getStatus().toUpperCase(Locale.ROOT)))
            .toList();

        if (decidedOrders.isEmpty()) {
            return 0.0;
        }

        long acceptedOrders = decidedOrders.stream()
            .filter(po -> !"REJECTED".equalsIgnoreCase(po.getStatus()))
            .count();

        return 100.0 * acceptedOrders / decidedOrders.size();
    }

    private long productReviewCount(
            SupplierProduct product,
            List<SupplierProductReview> allReviews) {
        return allReviews.stream()
            .filter(r -> r.getSupplier().getSupplierId()
                .equals(product.getSupplier().getSupplierId()))
            .filter(r -> same(r.getProductName(), product.getProductName()))
            .count();
    }

    private double productAverageRating(
            SupplierProduct product,
            List<SupplierProductReview> allReviews) {
        return allReviews.stream()
            .filter(r -> r.getSupplier().getSupplierId()
                .equals(product.getSupplier().getSupplierId()))
            .filter(r -> same(r.getProductName(), product.getProductName()))
            .mapToInt(SupplierProductReview::getRating)
            .average()
            .orElse(0.0);
    }

    /** True when a matching active, stocked catalogue offer exists but misses the deadline. */
    private boolean hasCatalogueMatchIgnoringDeadline(
            PurchaseRequest request,
            Set<Long> excludedSupplierIds) {

        return productRepository.findAll().stream()
            .filter(SupplierProduct::isActive)
            .filter(p -> p.getSupplier() != null
                && "ACTIVE".equalsIgnoreCase(p.getSupplier().getStatus()))
            .filter(p -> !excludedSupplierIds.contains(
                p.getSupplier().getSupplierId()))
            .filter(p -> p.getAvailableQuantity() != null
                && p.getAvailableQuantity() >= request.getQuantity())
            .filter(p -> p.getUnitPrice() != null
                && p.getUnitPrice().signum() > 0)
            .filter(p -> p.getEstimatedDeliveryDays() != null
                && p.getEstimatedDeliveryDays() > 0)
            .filter(p -> same(p.getProductName(), request.getItemName()))
            .filter(p -> same(p.getCategory(), request.getCategory()))
            .anyMatch(p -> request.getRequiredDeliveryDate() != null
                && LocalDate.now()
                    .plusDays(p.getEstimatedDeliveryDays())
                    .isAfter(request.getRequiredDeliveryDate()));
    }

    private void reserveStock(SupplierProduct selected, int quantity) {
        SupplierProduct product = productRepository.findByIdForUpdate(selected.getProductId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.CONFLICT, "Supplier catalogue product is no longer available."));
        if (!product.isActive() || product.getAvailableQuantity() == null
                || product.getAvailableQuantity() < quantity) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Supplier availability changed. Please retry supplier selection.");
        }
        product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
        productRepository.saveAndFlush(product);
    }

    private void restoreReservedStock(Supplier supplier, PurchaseRequest request) {
        productRepository.findAll().stream()
            .filter(p -> p.getSupplier() != null && p.getSupplier().getSupplierId().equals(supplier.getSupplierId()))
            .filter(p -> same(p.getProductName(), request.getItemName())
                && same(p.getCategory(), request.getCategory()))
            .findFirst()
            .ifPresent(p -> {
                SupplierProduct locked = productRepository.findByIdForUpdate(p.getProductId()).orElse(null);
                if (locked != null) {
                    locked.setAvailableQuantity(locked.getAvailableQuantity() + request.getQuantity());
                    productRepository.saveAndFlush(locked);
                    notificationService.notifyAllAdmins(
                        "Supplier stock restored",
                        locked.getProductName() + " stock at " + supplier.getSupplierName()
                            + " restored by " + request.getQuantity() + " units after the supplier allocation was released.",
                        "STOCK", "SUPPLIERS", supplier.getSupplierId());
                }
            });
    }

    private SupplierAssignment createAssignment(
            PurchaseRequest request,
            Supplier supplier,
            String actorEmail) {

        SupplierAssignment assignment = new SupplierAssignment();
        assignment.setPurchaseRequest(request);
        assignment.setSupplier(supplier);
        assignment.setAssignedByEmail(
            actorEmail == null ? "SYSTEM" : actorEmail);
        assignment.setAssignedByName("System");

        return assignmentRepository.save(assignment);
    }

    private void notifySupplier(
            Supplier supplier,
            PurchaseRequest request,
            PurchaseOrder po) {

        userRepository.findBySupplierId(supplier.getSupplierId())
            .ifPresent(user ->
                notificationService.notifyUser(
                    user.getUserId(),
                    "New purchase order waiting",
                    "Purchase order " + po.getPoNumber() +
                        " for " + request.getItemName() +
                        " (Request PR-" +
                        String.format(Locale.ROOT, "%04d",
                            request.getRequestNumber()) +
                        ") is waiting for your response.",
                    "PURCHASE_ORDER",
                    "SUPPLIER_ORDERS",
                    po.getPurchaseOrderId()));
    }

    private void notifyRequestStakeholders(
            PurchaseRequest request,
            PurchaseOrder po,
            Supplier supplier) {

        String message =
            "PO " + po.getPoNumber() +
            " was generated for " + supplier.getSupplierName() +
            " for request PR-" +
            String.format(Locale.ROOT, "%04d",
                request.getRequestNumber()) + ".";

        notificationService.notifyEmail(
            request.getRequesterEmail(),
            "Purchase order created",
            message,
            "PURCHASE_ORDER",
            "TRACK_REQUESTS",
            request.getRequestId());

        notificationService.notifyDepartmentManagers(
            request.getDepartment(),
            "Purchase order created",
            message,
            "PURCHASE_ORDER",
            "DEPARTMENT_REQUESTS",
            request.getRequestId());

        notificationService.notifyAllAdmins(
            "Purchase order created",
            message,
            "PURCHASE_ORDER",
            "PURCHASE_ORDERS",
            request.getRequestId());

        notifyAllProcurementManagers(
            "Purchase order created",
            message,
            request.getRequestId());
    }

    private void notifyNoSupplierFound(
            PurchaseRequest request,
            boolean deadlineBlocked) {

        String reason = deadlineBlocked
            ? "Matching suppliers have stock, but their catalogue delivery estimates miss the requester's required delivery date (" +
                request.getRequiredDeliveryDate() + ")."
            : "No active supplier has a matching product, sufficient stock and a valid catalogue offer.";

        notifyAllProcurementManagers(
            "Supplier selection requires review",
            "Request PR-" +
                String.format(Locale.ROOT, "%04d",
                    request.getRequestNumber()) +
                " is approved. " + reason +
                " Please review the request and arrange an appropriate sourcing option.",
            request.getRequestId());

        notificationService.notifyAllAdmins(
            "Supplier selection requires review",
            "Approved request PR-" +
                String.format(Locale.ROOT, "%04d",
                    request.getRequestNumber()) +
                " requires manual sourcing review. " + reason,
            "SUPPLIER",
            "PURCHASE_REQUESTS",
            request.getRequestId());
    }

    private void notifyAllProcurementManagers(
            String title,
            String message,
            Long requestId) {

        notificationService.notifyAllProcurementManagers(
            title,
            message,
            "PURCHASE_ORDER",
            "PROCUREMENT_REQUESTS",
            requestId);
    }

    private void recordHistory(
            PurchaseOrder po,
            String status,
            String comments,
            String email) {

        PurchaseOrderHistory history = new PurchaseOrderHistory();
        history.setPurchaseOrder(po);
        history.setStatus(status);
        history.setComments(comments);
        history.setChangedByEmail(email);

        historyRepository.save(history);
    }

    private boolean same(String left, String right) {
        return left != null && right != null
            && left.trim().equalsIgnoreCase(right.trim());
    }

    private String safe(String value) {
        return value == null ? "Not provided" : value.trim();
    }

}