package com.team4.procurement.entity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;

@Entity 
@Table(name="purchase_requests")
public class PurchaseRequest {
   @Id 
   @GeneratedValue (strategy = GenerationType.IDENTITY)
   private Long requestId;
   
   @Column(name = "request_number", unique = true)
   private Long requestNumber;

   @Column(name = "requester_email")
   private String requesterEmail;

   @NotBlank(message = "Requester name cannot be empty")
   private String requesterName;

   @NotBlank(message = "Department cannot be empty")
   private String department;
   @NotBlank(message = "Item name cannot be empty")
   private String itemName;
   @NotBlank(message = "Category is required")
   private String category;
   @Positive(message = "Quantity must be greater than zero")
   private int quantity;
   @NotNull(message = "Estimated price is required")
   @DecimalMin(value = "0.01", message = "Estimated price must be greater than zero")
   private BigDecimal estimatedPrice;
   @NotBlank(message = "Justification cannot be empty")
   private String justification;

   @NotNull(message = "Required delivery date is required")
   @FutureOrPresent(message = "Required delivery date cannot be in the past")
   private LocalDate requiredDeliveryDate;

   // Tracks the automatic sourcing outcome without changing approval status.
   private String sourcingStatus = "AWAITING_APPROVAL";
   private String status = "PENDING";
   private String approvalStage = "DEPARTMENT_MANAGER";
   @Column(nullable = false)
   private LocalDateTime createdAt;
   @Column(nullable = false)
   private LocalDateTime updatedAt;
   private LocalDateTime lastReminderAt;
   private String lastReminderStage;
   public Long getRequestId() {
    return requestId;
   }
   public void setRequestId(Long requestId) {
    this.requestId = requestId;
   }
   public Long getRequestNumber() { return requestNumber; }
   public void setRequestNumber(Long requestNumber) { this.requestNumber = requestNumber; }

   public String getRequesterEmail() {
      return requesterEmail;
   }

   public void setRequesterEmail(String requesterEmail) {
      this.requesterEmail = requesterEmail;
   }
   public String getRequesterName() {
    return requesterName;
   }
   public void setRequesterName(String requesterName) {
    this.requesterName = requesterName;
   }
   public String getDepartment() {
    return department;
   }
   public void setDepartment(String department) {
    this.department = department;
   }
   public String getItemName() {
    return itemName;
   }
   public void setItemName(String itemName) {
    this.itemName = itemName;
   }
   public String getCategory() {
    return category;
   }
   public void setCategory(String category) {
    this.category = category;
   }
   public int getQuantity() {
    return quantity;
   }
   public void setQuantity(int quantity) {
    this.quantity = quantity;
   }
   public BigDecimal getEstimatedPrice() {
    return estimatedPrice;
   }
   public void setEstimatedPrice(BigDecimal estimatedPrice) {
    this.estimatedPrice = estimatedPrice;
   }
   public String getJustification() {
    return justification;
   }
   public void setJustification(String justification) {
    this.justification = justification;
   }
   public LocalDate getRequiredDeliveryDate() { return requiredDeliveryDate; }
   public void setRequiredDeliveryDate(LocalDate requiredDeliveryDate) { this.requiredDeliveryDate = requiredDeliveryDate; }
   public String getSourcingStatus() { return sourcingStatus; }
   public void setSourcingStatus(String sourcingStatus) { this.sourcingStatus = sourcingStatus; }

   public String getStatus() {
    return status;
   }
   public void setStatus(String status) {
    this.status = status;
   }
   public String getApprovalStage() {
      return approvalStage;
   }
   public void setApprovalStage(String approvalStage) {
      this.approvalStage = approvalStage;
   }
   public LocalDateTime getCreatedAt() {
    return createdAt;
   }
   public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
   }
   public LocalDateTime getUpdatedAt() {
    return updatedAt;
   }
   public LocalDateTime getLastReminderAt(){return lastReminderAt;}
   public void setLastReminderAt(LocalDateTime v){lastReminderAt=v;}
   public String getLastReminderStage(){return lastReminderStage;}
   public void setLastReminderStage(String v){lastReminderStage=v;}
   public void setUpdatedAt(LocalDateTime updatedAt) {
    this.updatedAt = updatedAt;
   }

   @PrePersist
   public void onCreate() {
    createdAt = LocalDateTime.now();
    updatedAt = LocalDateTime.now();
    status = "PENDING";
    if (approvalStage == null) {
      approvalStage = "DEPARTMENT_MANAGER";
   }
   }

   @PreUpdate
   public void onUpdate() {
    updatedAt = LocalDateTime.now();
   }
}
