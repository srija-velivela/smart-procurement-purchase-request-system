package com.team4.procurement.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.dto.SupplierRegistrationRequest;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.SupplierRepository;
import com.team4.procurement.repository.UserRepository;
import com.team4.procurement.service.NotificationService;

@Service
public class SupplierRegistrationService {
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public SupplierRegistrationService(SupplierRepository supplierRepository, UserRepository userRepository,
            PasswordEncoder passwordEncoder, NotificationService notificationService) {
        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional
    public Supplier registerSupplier(SupplierRegistrationRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        // Existing supplier records are reused. This keeps their supplier ID,
        // assignments and purchase-order history intact and avoids duplicates.
        Supplier supplier = supplierRepository.findByEmailIgnoreCase(email).orElse(null);
        if (supplier == null) {
            supplier = new Supplier();
            supplier.setSupplierName(request.getSupplierName().trim());
            supplier.setContactPerson(request.getContactPerson().trim());
            supplier.setEmail(email);
            supplier.setPhone(request.getPhone().trim());
            supplier.setAddress(request.getAddress().trim());
            supplier.setCategory(request.getCategory().trim());
            supplier.setStatus("PENDING");
            supplier = supplierRepository.save(supplier);
        } else if (!"ACTIVE".equalsIgnoreCase(supplier.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This supplier record is not active. Contact the procurement administrator.");
        }

        User user = new User();
        user.setFullName(supplier.getContactPerson());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("SUPPLIER");
        user.setDepartment(null);
        user.setSupplierId(supplier.getSupplierId());
        user.setStatus("PENDING");
        userRepository.save(user);

        notificationService.notifyAllAdmins(
                "Supplier approval required",
                supplier.getSupplierName() + " is waiting for supplier portal approval.",
                "SUPPLIER_APPLICATION",
                "SUPPLIER_APPLICATIONS",
                supplier.getSupplierId());

        return supplier;
    }

    @Transactional(readOnly = true)
    public List<Supplier> getPendingApplications() {
        List<Supplier> suppliers = supplierRepository.findAll();
        Map<Long, User> linkedUsers = userRepository.findBySupplierIdIn(
                suppliers.stream().map(Supplier::getSupplierId).toList()).stream()
                .filter(u -> "SUPPLIER".equalsIgnoreCase(u.getRole()))
                .collect(Collectors.toMap(User::getSupplierId, Function.identity(), (a, b) -> a));
        return suppliers.stream().filter(s -> {
            User u = linkedUsers.get(s.getSupplierId());
            return "PENDING".equalsIgnoreCase(s.getStatus()) ||
                    ("ACTIVE".equalsIgnoreCase(s.getStatus()) && u != null && "PENDING".equalsIgnoreCase(u.getStatus()));
        }).sorted((a, b) -> a.getSupplierName().compareToIgnoreCase(b.getSupplierName())).toList();
    }

    @Transactional
    public Supplier verifySupplier(Long supplierId, String decision, String reason) {
        Supplier supplier = supplierRepository.findById(supplierId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier application not found"));
        User user = userRepository.findBySupplierId(supplierId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Supplier login account could not be found"));
        if (!"SUPPLIER".equalsIgnoreCase(user.getRole()) || !"PENDING".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This supplier application has already been reviewed");
        }
        String normalized = decision == null ? "" : decision.trim().toUpperCase(Locale.ROOT);
        if ("APPROVE".equals(normalized)) {
            if (!"ACTIVE".equalsIgnoreCase(supplier.getStatus())) supplier.setStatus("ACTIVE");
            supplier.setVerificationNote(null);
            user.setSupplierPortalApproved(true);
            user.setStatus("ACTIVE");
        } else if ("REJECT".equals(normalized)) {
            if (reason == null || reason.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection reason is required");
            // Do not deactivate a pre-existing supplier record just because its portal request was rejected.
            if ("PENDING".equalsIgnoreCase(supplier.getStatus())) {
                supplier.setStatus("REJECTED");
                supplier.setVerificationNote(reason.trim());
            }
            user.setSupplierPortalApproved(false);
            user.setStatus("INACTIVE");
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision must be APPROVE or REJECT");
        }
        supplierRepository.save(supplier);
        userRepository.save(user);
        return supplier;
    }
}
