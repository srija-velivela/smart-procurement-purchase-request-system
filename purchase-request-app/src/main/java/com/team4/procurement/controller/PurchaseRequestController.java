
package com.team4.procurement.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.team4.procurement.entity.PurchaseRequest;
import com.team4.procurement.service.PurchaseRequestService;

@RestController
@RequestMapping("/api/requests")
public class PurchaseRequestController {

    private final PurchaseRequestService service;

    public PurchaseRequestController(PurchaseRequestService service) {
        this.service = service;
    }

    @PostMapping
    public PurchaseRequest createRequest(
            @Valid @RequestBody PurchaseRequest request,
            Authentication authentication) {

        return service.createRequest(
                request,
                authentication.getName()
        );
    }

    @GetMapping
    public List<PurchaseRequest> getAllRequests(
            Authentication authentication) {

        return service.getAllRequests(
                authentication.getName()
        );
    }

    @GetMapping("/{id}")
    public PurchaseRequest getRequestById(
            @PathVariable Long id,
            Authentication authentication) {

        return service.getRequestById(
                id,
                authentication.getName()
        );
    }

    @PutMapping("/{id}")
    public PurchaseRequest updateRequest(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseRequest request,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ADMIN"));

        return service.updateRequest(
                id,
                request,
                authentication.getName(),
                isAdmin
        );
    }
}
