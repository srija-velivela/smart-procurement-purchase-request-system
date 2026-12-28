package com.team4.procurement.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "supplier_payments", uniqueConstraints = @UniqueConstraint(name = "uk_supplier_payment_po", columnNames = "purchase_order_id"))
public class SupplierPayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false, unique = true)
    private PurchaseOrder purchaseOrder;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 20)
    private String status = "INITIATED";
    @Column(length = 120)
    private String transactionReference;
    @Column(nullable = false, length = 180)
    private String initiatedByEmail;
    @Column(nullable = false)
    private LocalDateTime initiatedAt;
    @Column(length = 180)
    private String confirmedByEmail;
    private LocalDateTime confirmedAt;
    @Column(length = 1000)
    private String supplierComments;
    @PrePersist public void onCreate() { if (initiatedAt == null) initiatedAt = LocalDateTime.now(); if (status == null) status = "INITIATED"; }
    public Long getPaymentId(){return paymentId;}
    public PurchaseOrder getPurchaseOrder(){return purchaseOrder;} public void setPurchaseOrder(PurchaseOrder v){purchaseOrder=v;}
    public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public String getTransactionReference(){return transactionReference;} public void setTransactionReference(String v){transactionReference=v;}
    public String getInitiatedByEmail(){return initiatedByEmail;} public void setInitiatedByEmail(String v){initiatedByEmail=v;}
    public LocalDateTime getInitiatedAt(){return initiatedAt;} public void setInitiatedAt(LocalDateTime v){initiatedAt=v;}
    public String getConfirmedByEmail(){return confirmedByEmail;} public void setConfirmedByEmail(String v){confirmedByEmail=v;}
    public LocalDateTime getConfirmedAt(){return confirmedAt;} public void setConfirmedAt(LocalDateTime v){confirmedAt=v;}
    public String getSupplierComments(){return supplierComments;} public void setSupplierComments(String v){supplierComments=v;}
}
