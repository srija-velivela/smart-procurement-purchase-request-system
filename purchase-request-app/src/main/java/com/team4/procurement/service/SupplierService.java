package com.team4.procurement.service;

import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.repository.SupplierRepository;

@Service
public class SupplierService {
    private final SupplierRepository repository;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Supplier createSupplier(Supplier supplier) {
        supplier.setSupplierId(null);
        String email = normalizeEmail(supplier.getEmail());
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A supplier with this email already exists");
        }
        supplier.setEmail(email);
        supplier.setStatus("ACTIVE");
        return repository.save(supplier);
    }

    @Transactional(readOnly = true)
    public List<Supplier> getAllSuppliers(boolean adminView) {
        return adminView
            ? repository.findAll()
            : repository.findByStatusIgnoreCaseOrderBySupplierNameAsc("ACTIVE");
    }

    @Transactional(readOnly = true)
    public Supplier getSupplierById(Long supplierId, boolean adminView) {
        Supplier supplier = repository.findById(supplierId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Supplier not found with ID: " + supplierId));
        if (!adminView && !"ACTIVE".equalsIgnoreCase(supplier.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active supplier not found");
        }
        return supplier;
    }

    @Transactional
    public Supplier updateSupplier(Long supplierId, Supplier updatedSupplier) {
        Supplier existing = getSupplierById(supplierId, true);
        String email = normalizeEmail(updatedSupplier.getEmail());
        if (repository.existsByEmailIgnoreCaseAndSupplierIdNot(email, supplierId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Another supplier already uses this email");
        }
        existing.setSupplierName(updatedSupplier.getSupplierName().trim());
        existing.setContactPerson(updatedSupplier.getContactPerson().trim());
        existing.setEmail(email);
        existing.setPhone(updatedSupplier.getPhone().trim());
        existing.setAddress(updatedSupplier.getAddress().trim());
        existing.setCategory(updatedSupplier.getCategory().trim());
        return repository.save(existing);
    }

    @Transactional
    public Supplier updateSupplierStatus(Long supplierId, String newStatus) {
        Supplier existing = getSupplierById(supplierId, true);
        if (newStatus == null || (!newStatus.equalsIgnoreCase("ACTIVE")
                && !newStatus.equalsIgnoreCase("INACTIVE"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be ACTIVE or INACTIVE");
        }
        existing.setStatus(newStatus.trim().toUpperCase(Locale.ROOT));
        return repository.save(existing);
    }

    @Transactional
    public Supplier deleteSupplier(Long supplierId) {
        return updateSupplierStatus(supplierId, "INACTIVE");
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Supplier email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
