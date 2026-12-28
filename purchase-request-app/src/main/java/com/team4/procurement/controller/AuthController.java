package com.team4.procurement.controller;

import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.dto.SignupRequest;
import com.team4.procurement.dto.SupplierRegistrationRequest;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.entity.User;
import com.team4.procurement.service.SupplierRegistrationService;
import com.team4.procurement.service.UserService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService userService;
    private final SupplierRegistrationService supplierRegistrationService;

    public AuthController(UserService userService, SupplierRegistrationService supplierRegistrationService) {
        this.userService = userService;
        this.supplierRegistrationService = supplierRegistrationService;
    }

    @PostMapping("/signup")
    public User signup(@Valid @RequestBody SignupRequest request) {
        return userService.registerEmployee(request.getFullName(), request.getEmail(), request.getDepartment(), request.getPassword());
    }

    @PostMapping("/supplier-signup")
    public Supplier supplierSignup(@Valid @RequestBody SupplierRegistrationRequest request) {
        return supplierRegistrationService.registerSupplier(request);
    }

}
