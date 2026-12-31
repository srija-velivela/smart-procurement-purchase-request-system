package com.team4.procurement.service;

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
public class SupplierProductReviewService {
    private final SupplierProductReviewRepository reviews;
    private final PurchaseOrderRepository orders;
    private final UserRepository users;
    private final SupplierRepository suppliers;

    public SupplierProductReviewService(SupplierProductReviewRepository reviews,
            PurchaseOrderRepository orders, UserRepository users, SupplierRepository suppliers) {
        this.reviews = reviews; this.orders = orders; this.users = users; this.suppliers = suppliers;
    }

    @Transactional
    public SupplierProductReviewResponse submit(Long poId, SupplierProductReviewRequest input, Authentication auth) {
        User reviewer = activeUser(auth);
        PurchaseOrder po = orders.findByIdForUpdate(poId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        if (!"COMPLETED".equalsIgnoreCase(po.getStatus()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A review can be submitted only after the purchase order is completed.");
        PurchaseRequest request = po.getPurchaseRequest();
        boolean requester = "EMPLOYEE".equals(reviewer.getRole()) &&
            request.getRequesterEmail() != null && request.getRequesterEmail().equalsIgnoreCase(reviewer.getEmail());
        if (!requester)
            throw new AccessDeniedException("Only the employee who requested this purchase can review the completed product.");
        if (input.rating() == null || input.rating() < 1 || input.rating() > 5)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a rating from 1 to 5.");
        if (reviews.existsByPurchaseOrder_PurchaseOrderId(poId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A review has already been submitted for this purchase order.");

        SupplierProductReview review = new SupplierProductReview();
        review.setPurchaseOrder(po);
        review.setSupplier(po.getSupplierAssignment().getSupplier());
        review.setProductName(request.getItemName());
        review.setReviewer(reviewer);
        review.setRating(input.rating());
        review.setComments(input.comments() == null || input.comments().isBlank() ? null : input.comments().trim());
        return toResponse(reviews.save(review));
    }

    @Transactional(readOnly = true)
    public List<Long> myReviewedPurchaseOrders(Authentication auth) {
        User viewer = activeUser(auth);
        return reviews.findAll().stream()
            .filter(r -> {
                PurchaseRequest request = r.getPurchaseOrder().getPurchaseRequest();
                boolean requester = "EMPLOYEE".equals(viewer.getRole()) &&
                    request.getRequesterEmail() != null && request.getRequesterEmail().equalsIgnoreCase(viewer.getEmail());
                boolean departmentManager = "DEPARTMENT_MANAGER".equals(viewer.getRole()) &&
                    viewer.getDepartment() != null && viewer.getDepartment().equalsIgnoreCase(request.getDepartment());
                return requester || departmentManager;
            })
            .map(r -> r.getPurchaseOrder().getPurchaseOrderId()).toList();
    }

    @Transactional(readOnly = true)
    public List<SupplierProductReviewResponse> allReviews(Authentication auth) {
        User viewer = activeUser(auth);
        if (!List.of("ADMIN", "PROCUREMENT_MANAGER").contains(viewer.getRole()))
            throw new AccessDeniedException("Only Admin and Procurement Manager can view supplier reviews.");
        return reviews.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SupplierPerformanceResponse> performance(Authentication auth) {
        User viewer = activeUser(auth);

        if (!List.of("ADMIN", "PROCUREMENT_MANAGER").contains(viewer.getRole())) {
            throw new AccessDeniedException(
                "Only Admin and Procurement Manager can view supplier performance."
            );
        }

        List<SupplierProductReview> all = reviews.findAll();
        List<SupplierPerformanceResponse> result = new java.util.ArrayList<>();

        for (Supplier supplier :
                suppliers.findByStatusIgnoreCaseOrderBySupplierNameAsc("ACTIVE")) {

            List<SupplierProductReview> supplierReviews = all.stream()
                .filter(r -> r.getSupplier().getSupplierId()
                    .equals(supplier.getSupplierId()))
                .toList();

            long count = supplierReviews.size();

            double average = supplierReviews.stream()
                .mapToInt(SupplierProductReview::getRating)
                .average()
                .orElse(0.0);

            result.add(new SupplierPerformanceResponse(
                supplier.getSupplierId(),
                supplier.getSupplierName(),
                count,
                Math.round(average * 100.0) / 100.0
            ));
        }

        return result;
    }

    private User activeUser(Authentication auth) {
        User user = users.findByEmail(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) throw new AccessDeniedException("Account is inactive.");
        return user;
    }

    private SupplierProductReviewResponse toResponse(SupplierProductReview r) {
        return new SupplierProductReviewResponse(r.getReviewId(), r.getPurchaseOrder().getPurchaseOrderId(),
            r.getPurchaseOrder().getPoNumber(), r.getSupplier().getSupplierId(), r.getSupplier().getSupplierName(),
            r.getProductName(), r.getReviewer().getFullName(), r.getRating(), r.getComments(), r.getCreatedAt());
    }
}
