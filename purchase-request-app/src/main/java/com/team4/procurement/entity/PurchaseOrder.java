package com.team4.procurement.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "purchase_orders", uniqueConstraints = {
    @UniqueConstraint(name = "uk_purchase_order_request", columnNames = "request_id"),
    @UniqueConstraint(name = "uk_purchase_order_number", columnNames = "po_number")
})
public class PurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long purchaseOrderId;

    @Column(name = "po_number", unique = true, length = 40)
    private String poNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    private PurchaseRequest purchaseRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_assignment_id", nullable = false)
    private SupplierAssignment supplierAssignment;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    private LocalDate expectedDeliveryDate;

    @Column(nullable = false, length = 24)
    private String status = "GENERATED";

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false)
    private String createdByEmail;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime orderPlacedAt;
    private LocalDateTime acknowledgedAt;
    private LocalDateTime shippedAt;
    private LocalDateTime deliveryReportedAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime completedAt;
    private LocalDateTime lastReminderAt;
    private String lastReminderStage;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) status = "GENERATED";
    }

    public Long getPurchaseOrderId() { return purchaseOrderId; }
    public void setPurchaseOrderId(Long purchaseOrderId) { this.purchaseOrderId = purchaseOrderId; }
    public String getPoNumber() { return poNumber; }
    public void setPoNumber(String poNumber) { this.poNumber = poNumber; }
    public PurchaseRequest getPurchaseRequest() { return purchaseRequest; }
    public void setPurchaseRequest(PurchaseRequest purchaseRequest) { this.purchaseRequest = purchaseRequest; }
    public SupplierAssignment getSupplierAssignment() { return supplierAssignment; }
    public void setSupplierAssignment(SupplierAssignment supplierAssignment) { this.supplierAssignment = supplierAssignment; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public LocalDate getExpectedDeliveryDate() { return expectedDeliveryDate; }
    public void setExpectedDeliveryDate(LocalDate expectedDeliveryDate) { this.expectedDeliveryDate = expectedDeliveryDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getCreatedByEmail() { return createdByEmail; }
    public void setCreatedByEmail(String createdByEmail) { this.createdByEmail = createdByEmail; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getOrderPlacedAt() { return orderPlacedAt; }
    public void setOrderPlacedAt(LocalDateTime orderPlacedAt) { this.orderPlacedAt = orderPlacedAt; }
    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
    public LocalDateTime getShippedAt() { return shippedAt; }
    public void setShippedAt(LocalDateTime shippedAt) { this.shippedAt = shippedAt; }
    public LocalDateTime getDeliveryReportedAt() { return deliveryReportedAt; }
    public void setDeliveryReportedAt(LocalDateTime deliveryReportedAt) { this.deliveryReportedAt = deliveryReportedAt; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public LocalDateTime getLastReminderAt(){return lastReminderAt;}
    public void setLastReminderAt(LocalDateTime v){lastReminderAt=v;}
    public String getLastReminderStage(){return lastReminderStage;}
    public void setLastReminderStage(String v){lastReminderStage=v;}
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
