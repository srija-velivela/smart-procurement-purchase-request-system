
package com.team4.procurement.controller;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.team4.procurement.dto.SignupRequest;
import com.team4.procurement.entity.User;
import com.team4.procurement.service.UserService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/signup")
    public User signup(@Valid @RequestBody SignupRequest request) {

        return userService.registerEmployee(
                request.getFullName(),
                request.getEmail(),
                request.getDepartment(),
                request.getPassword()
        );
    }
}
