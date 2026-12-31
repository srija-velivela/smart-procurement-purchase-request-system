
package com.team4.procurement.dto;

import jakarta.validation.constraints.NotBlank;

public class SupplierVerificationRequest {

    @NotBlank(message = "Decision is required")
    private String decision;

    private String reason;

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
