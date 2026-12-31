package com.team4.procurement.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.entity.Supplier;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.SupplierRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class SupplierService {
    private final SupplierRepository repository;
    private final UserRepository userRepository;

    public SupplierService(SupplierRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Supplier createSupplier(Supplier supplier) {
        supplier.setSupplierId(null);
        String email = normalizeEmail(supplier.getEmail());
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A supplier with this email already exists");
        }
        supplier.setEmail(email);
        supplier.setStatus("ACTIVE");
        return repository.save(supplier);
    }

    @Transactional(readOnly = true)
    public List<Supplier> getAllSuppliers(boolean adminView) {
        List<Supplier> suppliers = adminView ? repository.findAll() : repository.findByStatusIgnoreCaseOrderBySupplierNameAsc("ACTIVE");
        populatePortalAccountFlags(suppliers);
        return suppliers;
    }

    @Transactional(readOnly = true)
    public Supplier getSupplierById(Long supplierId, boolean adminView) {
        Supplier supplier = repository.findById(supplierId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found with ID: " + supplierId));
        if (!adminView && !"ACTIVE".equalsIgnoreCase(supplier.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active supplier not found");
        }
        populatePortalAccountFlags(List.of(supplier));
        return supplier;
    }

    @Transactional
    public Supplier updateSupplier(Long supplierId, Supplier updatedSupplier) {
        Supplier existing = getSupplierById(supplierId, true);
        String email = normalizeEmail(updatedSupplier.getEmail());
        if (repository.existsByEmailIgnoreCaseAndSupplierIdNot(email, supplierId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another supplier already uses this email");
        }
        User linkedUser = userRepository.findBySupplierId(supplierId).orElse(null);
        if (linkedUser != null && !linkedUser.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The updated email is already used by another account");
        }
        existing.setSupplierName(updatedSupplier.getSupplierName().trim());
        existing.setContactPerson(updatedSupplier.getContactPerson().trim());
        existing.setEmail(email);
        existing.setPhone(updatedSupplier.getPhone().trim());
        existing.setAddress(updatedSupplier.getAddress().trim());
        existing.setCategory(updatedSupplier.getCategory().trim());
        if (linkedUser != null) {
            linkedUser.setFullName(existing.getContactPerson());
            linkedUser.setEmail(email);
            userRepository.save(linkedUser);
        }
        return repository.save(existing);
    }

    @Transactional
    public Supplier updateSupplierStatus(Long supplierId, String newStatus) {
        Supplier existing = repository.findById(supplierId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
        if (newStatus == null || (!newStatus.equalsIgnoreCase("ACTIVE") && !newStatus.equalsIgnoreCase("INACTIVE"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be ACTIVE or INACTIVE");
        }
        String normalized = newStatus.trim().toUpperCase(Locale.ROOT);
        if ("PENDING".equalsIgnoreCase(existing.getStatus()) || "REJECTED".equalsIgnoreCase(existing.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pending or rejected applications must be handled through Applications");
        }
        existing.setStatus(normalized);
        userRepository.findBySupplierId(supplierId).ifPresent(user -> {
            if ("INACTIVE".equals(normalized)) {
                user.setStatus("INACTIVE");
            } else if (Boolean.TRUE.equals(user.getSupplierPortalApproved()) && "SUPPLIER".equalsIgnoreCase(user.getRole())) {
                user.setStatus("ACTIVE");
            }
            userRepository.save(user);
        });
        return repository.save(existing);
    }

    @Transactional
    public Supplier deleteSupplier(Long supplierId) {
        return updateSupplierStatus(supplierId, "INACTIVE");
    }

    private void populatePortalAccountFlags(List<Supplier> suppliers) {
        if (suppliers.isEmpty()) return;
        Set<Long> ids = suppliers.stream().map(Supplier::getSupplierId).collect(Collectors.toSet());
        List<User> linkedUsers = userRepository.findBySupplierIdIn(ids).stream()
                .filter(user -> "SUPPLIER".equalsIgnoreCase(user.getRole())).toList();
        Set<Long> linkedIds = linkedUsers.stream().map(User::getSupplierId).collect(Collectors.toSet());
        Set<Long> activeIds = linkedUsers.stream()
                .filter(user -> "ACTIVE".equalsIgnoreCase(user.getStatus()))
                .map(User::getSupplierId).collect(Collectors.toSet());
        suppliers.forEach(supplier -> {
            supplier.setPortalAccountExists(linkedIds.contains(supplier.getSupplierId()));
            supplier.setPortalAccountActive(activeIds.contains(supplier.getSupplierId()));
        });
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Supplier email is required");
        return email.trim().toLowerCase(Locale.ROOT);
    }

}
