
package com.team4.procurement.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.entity.User;
import com.team4.procurement.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository repository,
            PasswordEncoder passwordEncoder) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    // Public signup: always creates a pending Employee account
    public User registerEmployee(
            String fullName,
            String email,
            String department,
            String password) {

        if (fullName == null || fullName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name is required"
            );
        }

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email is required"
            );
        }

        if (department == null || department.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Department is required"
            );
        }

        if (password == null || password.length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters"
            );
        }

        String normalizedEmail = email.trim().toLowerCase();

        if (repository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        User user = new User();

        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setDepartment(department.trim());

        // Never accept a role or status from public signup
        user.setRole("EMPLOYEE");
        user.setStatus("PENDING");

        user.setPassword(passwordEncoder.encode(password));

        return repository.save(user);
    }

    // Admin creates a user
    public User createUser(User user) {

        if (user.getPassword() == null ||
                user.getPassword().length() < 8) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters"
            );
        }

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email is required"
            );
        }

        String normalizedEmail = user.getEmail().trim().toLowerCase();

        if (repository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        if (!isValidRole(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user role"
            );
        }

        validateDepartment(user);

        user.setUserId(null);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus("ACTIVE");

        return repository.save(user);
    }

    // Get all users
    public List<User> getAllUsers() {
        return repository.findAll();
    }

    // Get logged-in user by email
    public User getUserByEmail(String email) {

        User user = repository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account is not active"
            );
        }

        return user;
    }

    // Get user by ID
    public User getUserById(Long userId) {

        return repository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found with ID: " + userId
                ));
    }

    // Update user
    public User updateUser(Long userId, User updatedUser) {

        User existingUser = getUserById(userId);

        if (updatedUser.getEmail() == null ||
                updatedUser.getEmail().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email is required"
            );
        }

        String normalizedEmail = updatedUser.getEmail()
                .trim()
                .toLowerCase();

        if (!existingUser.getEmail().equalsIgnoreCase(normalizedEmail)
                && repository.existsByEmail(normalizedEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        if (!isValidRole(updatedUser.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user role"
            );
        }

        validateDepartment(updatedUser);

        existingUser.setFullName(updatedUser.getFullName());
        existingUser.setEmail(normalizedEmail);
        existingUser.setDepartment(updatedUser.getDepartment());
        existingUser.setRole(updatedUser.getRole());

        if (updatedUser.getPassword() != null
                && !updatedUser.getPassword().isBlank()) {

            if (updatedUser.getPassword().length() < 8) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Password must contain at least 8 characters"
                );
            }

            existingUser.setPassword(
                    passwordEncoder.encode(updatedUser.getPassword())
            );
        }

        return repository.save(existingUser);
    }

    // Activate or deactivate user
    public User updateUserStatus(Long userId, String newStatus) {

        User existingUser = getUserById(userId);

        if (newStatus == null ||
                (!newStatus.equalsIgnoreCase("ACTIVE") &&
                 !newStatus.equalsIgnoreCase("INACTIVE"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user status"
            );
        }

        existingUser.setStatus(newStatus.toUpperCase());

        return repository.save(existingUser);
    }

    // Soft delete user
    public User deleteUser(Long userId) {

        User existingUser = getUserById(userId);
        existingUser.setStatus("INACTIVE");

        return repository.save(existingUser);
    }

    // Validate roles
    private boolean isValidRole(String role) {

        return role != null &&
                (role.equals("EMPLOYEE") ||
                 role.equals("DEPARTMENT_MANAGER") ||
                 role.equals("PROCUREMENT_MANAGER") ||
                 role.equals("ADMIN"));
    }

    // Validate department
    private void validateDepartment(User user) {

        String role = user.getRole();
        String department = user.getDepartment();

        if ("ADMIN".equals(role) ||
                "PROCUREMENT_MANAGER".equals(role)) {

            user.setDepartment(null);
            return;
        }

        if (department == null || department.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Department is required for this role"
            );
        }

        user.setDepartment(department.trim());
    }
}
