
package com.team4.procurement.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.team4.procurement.entity.Supplier;
import com.team4.procurement.repository.SupplierRepository;

@Service
public class SupplierService {

    private final SupplierRepository repository;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    // Add a new supplier
    public Supplier createSupplier(Supplier supplier) {

        supplier.setSupplierId(null);

        if (repository.existsByEmailIgnoreCase(supplier.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A supplier with this email already exists"
            );
        }

        supplier.setStatus("ACTIVE");

        return repository.save(supplier);
    }

    // Get all suppliers
    public List<Supplier> getAllSuppliers() {
        return repository.findAll();
    }

    // Get supplier by ID
    public Supplier getSupplierById(Long supplierId) {

        return repository.findById(supplierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Supplier not found with ID: " + supplierId
                ));
    }

    // Update supplier details
    public Supplier updateSupplier(Long supplierId, Supplier updatedSupplier) {

        Supplier existingSupplier = getSupplierById(supplierId);

        if (repository.existsByEmailIgnoreCaseAndSupplierIdNot(
                updatedSupplier.getEmail(), supplierId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another supplier already uses this email"
            );
        }

        existingSupplier.setSupplierName(updatedSupplier.getSupplierName());
        existingSupplier.setContactPerson(updatedSupplier.getContactPerson());
        existingSupplier.setEmail(updatedSupplier.getEmail());
        existingSupplier.setPhone(updatedSupplier.getPhone());
        existingSupplier.setAddress(updatedSupplier.getAddress());
        existingSupplier.setCategory(updatedSupplier.getCategory());

        return repository.save(existingSupplier);
    }

    // Activate or deactivate supplier
    public Supplier updateSupplierStatus(Long supplierId, String newStatus) {

        Supplier existingSupplier = getSupplierById(supplierId);

        if (newStatus == null ||
                (!newStatus.equals("ACTIVE") &&
                 !newStatus.equals("INACTIVE"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid supplier status"
            );
        }

        existingSupplier.setStatus(newStatus);

        return repository.save(existingSupplier);
    }

    // Deactivate supplier instead of permanently deleting
    public Supplier deleteSupplier(Long supplierId) {

        Supplier existingSupplier = getSupplierById(supplierId);

        existingSupplier.setStatus("INACTIVE");

        return repository.save(existingSupplier);
    }
}
