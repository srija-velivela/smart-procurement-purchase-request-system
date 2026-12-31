package com.team4.procurement.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name="procurement_budget")
public class ProcurementBudget {
    @Id private Long budgetId = 1L;
    @Column(nullable=false, precision=16, scale=2) private BigDecimal totalBudget;
    @Column(nullable=false, length=180) private String updatedByEmail;
    @Column(nullable=false) private LocalDateTime updatedAt;
    @PrePersist @PreUpdate public void touch(){updatedAt=LocalDateTime.now();}
    public Long getBudgetId(){return budgetId;} public void setBudgetId(Long v){budgetId=v;}
    public BigDecimal getTotalBudget(){return totalBudget;} public void setTotalBudget(BigDecimal v){totalBudget=v;}
    public String getUpdatedByEmail(){return updatedByEmail;} public void setUpdatedByEmail(String v){updatedByEmail=v;}
    public LocalDateTime getUpdatedAt(){return updatedAt;}
}
