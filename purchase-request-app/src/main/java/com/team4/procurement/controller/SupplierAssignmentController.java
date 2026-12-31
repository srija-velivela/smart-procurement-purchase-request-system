package com.team4.procurement.controller;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.dto.SupplierAssignmentRequest;
import com.team4.procurement.dto.SupplierAssignmentResponse;
import com.team4.procurement.service.SupplierAssignmentService;

@RestController
@RequestMapping("/api/requests/{requestId}/supplier-assignments")
public class SupplierAssignmentController {
    private final SupplierAssignmentService service;

    public SupplierAssignmentController(SupplierAssignmentService service) {
        this.service = service;
    }

    @PostMapping
    public SupplierAssignmentResponse assignSupplier(
            @PathVariable Long requestId,
            @Valid @RequestBody SupplierAssignmentRequest request,
            Authentication authentication) {
        return service.assignSupplier(requestId, request, authentication);
    }

    @GetMapping
    public List<SupplierAssignmentResponse> getAssignmentHistory(
            @PathVariable Long requestId,
            Authentication authentication) {
        return service.getAssignmentHistory(requestId, authentication);
    }
}
