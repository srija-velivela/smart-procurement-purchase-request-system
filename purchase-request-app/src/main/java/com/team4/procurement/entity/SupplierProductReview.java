package com.team4.procurement.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "supplier_product_reviews",
       uniqueConstraints = @UniqueConstraint(name = "uk_supplier_review_po", columnNames = "purchase_order_id"))
public class SupplierProductReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reviewId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false, unique = true)
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(nullable = false, length = 160)
    private String productName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_user_id", nullable = false)
    private User reviewer;

    @Column(nullable = false)
    private Integer rating;

    @Column(length = 1500)
    private String comments;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getReviewId() { return reviewId; }
    public PurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public void setPurchaseOrder(PurchaseOrder value) { purchaseOrder = value; }
    public Supplier getSupplier() { return supplier; }
    public void setSupplier(Supplier value) { supplier = value; }
    public String getProductName() { return productName; }
    public void setProductName(String value) { productName = value; }
    public User getReviewer() { return reviewer; }
    public void setReviewer(User value) { reviewer = value; }
    public Integer getRating() { return rating; }
    public void setRating(Integer value) { rating = value; }
    public String getComments() { return comments; }
    public void setComments(String value) { comments = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
