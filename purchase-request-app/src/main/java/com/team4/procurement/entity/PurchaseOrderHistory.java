package com.team4.procurement.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "purchase_order_history")
public class PurchaseOrderHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long historyId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(length = 1000)
    private String comments;

    @Column(nullable = false)
    private String changedByEmail;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    @PrePersist
    public void onCreate() { changedAt = LocalDateTime.now(); }

    public Long getHistoryId() { return historyId; }
    public PurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public void setPurchaseOrder(PurchaseOrder purchaseOrder) { this.purchaseOrder = purchaseOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public String getChangedByEmail() { return changedByEmail; }
    public void setChangedByEmail(String changedByEmail) { this.changedByEmail = changedByEmail; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
