package com.team4.procurement.controller;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.service.SupplierService;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {
    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @PostMapping
    public Supplier createSupplier(@Valid @RequestBody Supplier supplier) {
        return service.createSupplier(supplier);
    }

    @GetMapping
    public List<Supplier> getAllSuppliers(Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return service.getAllSuppliers(isAdmin);
    }

    @GetMapping("/{id}")
    public Supplier getSupplierById(
            @PathVariable Long id, Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return service.getSupplierById(id, isAdmin);
    }

    @PutMapping("/{id}")
    public Supplier updateSupplier(
            @PathVariable Long id, @Valid @RequestBody Supplier supplier) {
        return service.updateSupplier(id, supplier);
    }

    @PatchMapping("/{id}/status")
    public Supplier updateSupplierStatus(
            @PathVariable Long id, @RequestParam String status) {
        return service.updateSupplierStatus(id, status);
    }

    @DeleteMapping("/{id}")
    public Supplier deleteSupplier(@PathVariable Long id) {
        return service.deleteSupplier(id);
    }
}
