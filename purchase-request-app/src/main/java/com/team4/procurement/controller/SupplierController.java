
package com.team4.procurement.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.team4.procurement.dto.SupplierVerificationRequest;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.service.SupplierRegistrationService;
import com.team4.procurement.service.SupplierService;
import com.team4.procurement.service.SupplierProductService;
import com.team4.procurement.entity.SupplierProduct;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService service;
    private final SupplierRegistrationService registrationService;
    private final SupplierProductService productService;

    public SupplierController(
            SupplierService service,
            SupplierRegistrationService registrationService,
            SupplierProductService productService) {

        this.service = service;
        this.registrationService = registrationService;
        this.productService = productService;
    }

    @GetMapping("/applications")
    public List<Supplier> getPendingApplications() {
        return registrationService.getPendingApplications();
    }

    @PatchMapping("/{id}/verification")
    public Supplier verifySupplier(
            @PathVariable Long id,
            @Valid @RequestBody SupplierVerificationRequest request) {

        return registrationService.verifySupplier(
                id,
                request.getDecision(),
                request.getReason()
        );
    }

    @GetMapping
    public List<Supplier> getAllSuppliers(Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        return service.getAllSuppliers(isAdmin);
    }


    @GetMapping("/{id}/products")
    public List<SupplierProduct> getSupplierProducts(@PathVariable Long id) {
        return productService.listForSupplier(id);
    }

    @GetMapping("/{id}")
    public Supplier getSupplierById(
            @PathVariable Long id,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        return service.getSupplierById(id, isAdmin);
    }

    @PutMapping("/{id}")
    public Supplier updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody Supplier supplier) {

        return service.updateSupplier(id, supplier);
    }

    @PatchMapping("/{id}/status")
    public Supplier updateSupplierStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        return service.updateSupplierStatus(id, status);
    }

    @DeleteMapping("/{id}")
    public Supplier deleteSupplier(@PathVariable Long id) {
        return service.deleteSupplier(id);
    }
}
