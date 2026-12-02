
package com.team4.procurement.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.team4.procurement.entity.User;
import com.team4.procurement.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    // Get logged-in user's profile
    @GetMapping("/me")
    public User getCurrentUser(Authentication authentication) {
        return service.getUserByEmail(authentication.getName());
    }

    // Create user
    @PostMapping
    public User createUser(@Valid @RequestBody User user) {
        return service.createUser(user);
    }

    // Get all users
    @GetMapping
    public List<User> getAllUsers() {
        return service.getAllUsers();
    }

    // Get user by ID
    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        return service.getUserById(id);
    }

    // Update user
    @PutMapping("/{id}")
    public User updateUser(
            @PathVariable Long id,
            @Valid @RequestBody User user) {
        return service.updateUser(id, user);
    }

    // Update user status
    @PatchMapping("/{id}/status")
    public User updateUserStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        return service.updateUserStatus(id, status);
    }

    // Deactivate user
    @DeleteMapping("/{id}")
    public User deleteUser(@PathVariable Long id) {
        return service.deleteUser(id);
    }
}
