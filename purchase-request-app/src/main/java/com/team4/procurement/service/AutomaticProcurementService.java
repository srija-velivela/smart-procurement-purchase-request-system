
package com.team4.procurement.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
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

        SupplierProduct next = selectBestProduct(request, excludedSupplierIds);

        if (next == null) {
            request.setSourcingStatus("REVIEW_REQUIRED");
            requestRepository.save(request);

            notifyAllProcurementManagers(
                "No alternate supplier available",
                "Supplier rejection for PO " + po.getPoNumber() +
                    " could not be resolved within the request's delivery deadline. Please review the request.",
                request.getRequestId());

            return false;
        }

        SupplierAssignment previous = po.getSupplierAssignment();

        productRepository.findAll().stream()
            .filter(p -> p.getSupplier().getSupplierId()
                .equals(previous.getSupplier().getSupplierId()))
            .filter(p -> same(p.getProductName(), request.getItemName())
                && same(p.getCategory(), request.getCategory()))
            .findFirst()
            .ifPresent(p -> {
                p.setAvailableQuantity(
                    p.getAvailableQuantity() + request.getQuantity());
                productRepository.save(p);
            });

        reserveStock(next, request.getQuantity());

        previous.setActive(false);
        assignmentRepository.save(previous);

        SupplierAssignment replacement =
            createAssignment(request, next.getSupplier(), "SYSTEM");

        po.setSupplierAssignment(replacement);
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
            "Alternate supplier assigned",
            "PO " + po.getPoNumber() + " is now assigned to " +
                next.getSupplier().getSupplierName() + ".",
            request.getRequestId());

        return true;
    }

    /**
     * Selects the best eligible supplier product.
     * Reviews are used only as a tie-breaker when all close contenders
     * have reviews. Suppliers without reviews are never penalised.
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

        BigDecimal lowestPrice = eligible.stream()
            .map(SupplierProduct::getUnitPrice)
            .min(BigDecimal::compareTo)
            .orElseThrow();

        int fastestDays = eligible.stream()
            .mapToInt(SupplierProduct::getEstimatedDeliveryDays)
            .min()
            .orElseThrow();

        List<PurchaseOrder> allOrders = poRepository.findAll();
        List<SupplierProductReview> allReviews = reviewRepository.findAll();

        List<ScoredProduct> scored = new ArrayList<>();

        for (SupplierProduct product : eligible) {

            List<PurchaseOrder> supplierOrders = allOrders.stream()
                .filter(po -> po.getSupplierAssignment() != null
                    && po.getSupplierAssignment().getSupplier() != null)
                .filter(po -> po.getSupplierAssignment().getSupplier()
                    .getSupplierId().equals(
                        product.getSupplier().getSupplierId()))
                .toList();

            double priceScore =
                ratio(lowestPrice, product.getUnitPrice());

            long deliveredWithDate = supplierOrders.stream()
                .filter(po -> po.getDeliveredAt() != null
                    && po.getExpectedDeliveryDate() != null)
                .count();

            long onTime = supplierOrders.stream()
                .filter(po -> po.getDeliveredAt() != null
                    && po.getExpectedDeliveryDate() != null)
                .filter(po -> !po.getDeliveredAt().toLocalDate()
                    .isAfter(po.getExpectedDeliveryDate()))
                .count();

            List<PurchaseOrder> decidedOrders = supplierOrders.stream()
                .filter(po -> List.of(
                    "ACKNOWLEDGED",
                    "SHIPPED",
                    "DELIVERY_REPORTED",
                    "DELIVERED",
                    "COMPLETED",
                    "REJECTED"
                ).contains(po.getStatus().toUpperCase(Locale.ROOT)))
                .toList();

            long acceptedOrders = decidedOrders.stream()
                .filter(po -> !"REJECTED".equalsIgnoreCase(po.getStatus()))
                .count();

            // Price contributes 35%.
            double weighted = priceScore * 35.0;
            double availableWeight = 35.0;

            // Delivery contributes 20%.
            if (deliveredWithDate > 0) {
                double deliveryScore =
                    100.0 * onTime / deliveredWithDate;

                weighted += deliveryScore * 20.0;
                availableWeight += 20.0;
            } else {
                double deliveryScore =
                    100.0 * fastestDays /
                        product.getEstimatedDeliveryDays();

                weighted += deliveryScore * 20.0;
                availableWeight += 20.0;
            }

            // Reliability contributes 20% when order history exists.
            if (!decidedOrders.isEmpty()) {
                double reliabilityScore =
                    100.0 * acceptedOrders / decidedOrders.size();

                weighted += reliabilityScore * 20.0;
                availableWeight += 20.0;
            }

            double operationalScore = weighted / availableWeight;

            List<SupplierProductReview> productReviews = allReviews.stream()
                .filter(r -> r.getSupplier().getSupplierId()
                    .equals(product.getSupplier().getSupplierId()))
                .filter(r -> same(
                    r.getProductName(), product.getProductName()))
                .toList();

            double averageRating = productReviews.stream()
                .mapToInt(SupplierProductReview::getRating)
                .average()
                .orElse(0.0);

            scored.add(new ScoredProduct(
                product,
                operationalScore,
                productReviews.size(),
                averageRating));
        }

        double highestScore = scored.stream()
            .mapToDouble(ScoredProduct::score)
            .max()
            .orElseThrow();

        // Operational scores within 2 points are considered close.
        List<ScoredProduct> contenders = scored.stream()
            .filter(s -> highestScore - s.score() <= 2.0)
            .toList();

        // Ratings are used only if every close contender has reviews.
        boolean allHaveReviews = contenders.stream()
            .allMatch(s -> s.reviewCount() > 0);

        Comparator<ScoredProduct> selectionComparator;

        if (allHaveReviews) {
            selectionComparator = Comparator
                .comparingDouble(ScoredProduct::averageRating)
                .thenComparingDouble(ScoredProduct::score)
                .thenComparing(
                    s -> s.product().getUnitPrice(),
                    Comparator.reverseOrder())
                .thenComparing(
                    s -> s.product().getEstimatedDeliveryDays(),
                    Comparator.reverseOrder());
        } else {
            // No-review suppliers are not disadvantaged.
            // Operational performance decides this selection.
            selectionComparator = Comparator
                .comparingDouble(ScoredProduct::score)
                .thenComparing(
                    s -> s.product().getUnitPrice(),
                    Comparator.reverseOrder())
                .thenComparing(
                    s -> s.product().getEstimatedDeliveryDays(),
                    Comparator.reverseOrder());
        }

        return contenders.stream()
            .max(selectionComparator)
            .orElseThrow()
            .product();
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

    private void reserveStock(SupplierProduct product, int quantity) {
        if (product.getAvailableQuantity() < quantity) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Supplier availability changed. Please retry supplier selection.");
        }

        product.setAvailableQuantity(
            product.getAvailableQuantity() - quantity);

        productRepository.save(product);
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

    private double ratio(BigDecimal lowest, BigDecimal value) {
        return lowest.multiply(BigDecimal.valueOf(100))
            .divide(value, 4, java.math.RoundingMode.HALF_UP)
            .doubleValue();
    }

    private String safe(String value) {
        return value == null ? "Not provided" : value.trim();
    }

    private record ScoredProduct(
        SupplierProduct product,
        double score,
        long reviewCount,
        double averageRating
    ) { }
}
