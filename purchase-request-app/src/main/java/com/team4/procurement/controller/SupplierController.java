
package com.team4.procurement.controller;

import java.util.List;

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

    // Add supplier
    @PostMapping
    public Supplier createSupplier(@Valid @RequestBody Supplier supplier) {

        return service.createSupplier(supplier);
    }

    // Get all suppliers
    @GetMapping
    public List<Supplier> getAllSuppliers() {

        return service.getAllSuppliers();
    }

    // Get supplier by ID
    @GetMapping("/{id}")
    public Supplier getSupplierById(@PathVariable Long id) {

        return service.getSupplierById(id);
    }

    // Update supplier
    @PutMapping("/{id}")
    public Supplier updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody Supplier supplier) {

        return service.updateSupplier(id, supplier);
    }

    // Activate or deactivate supplier
    @PatchMapping("/{id}/status")
    public Supplier updateSupplierStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        return service.updateSupplierStatus(id, status);
    }

    // Soft delete supplier
    @DeleteMapping("/{id}")
    public Supplier deleteSupplier(@PathVariable Long id) {

        return service.deleteSupplier(id);
    }

}
