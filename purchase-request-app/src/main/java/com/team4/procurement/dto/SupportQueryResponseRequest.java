
package com.team4.procurement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupportQueryResponseRequest(

    @NotBlank(message = "Admin response is required")
    @Size(max = 3000, message = "Response cannot exceed 3000 characters")
    String adminResponse,

    @NotBlank(message = "Status is required")
    @Pattern(
        regexp = "OPEN|IN_PROGRESS|RESOLVED",
        message = "Invalid query status"
    )
    String status

) {}
