
package com.team4.procurement.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.PurchaseRequestNotFoundException;
import com.team4.procurement.entity.PurchaseRequest;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.PurchaseRequestRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository repository;
    private final UserRepository userRepository;

    public PurchaseRequestService(
            PurchaseRequestRepository repository,
            UserRepository userRepository) {

        this.repository = repository;
        this.userRepository = userRepository;
    }

    private User getActiveUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"
                ));

        if (!"ACTIVE".equals(user.getStatus())) {
            throw new AccessDeniedException(
                    "Your account is inactive"
            );
        }

        return user;
    }

    // Create a request using the logged-in user's identity.
    public PurchaseRequest createRequest(
            PurchaseRequest request,
            String requesterEmail) {

        User user = getActiveUser(requesterEmail);

        String role = user.getRole();

        if (!"EMPLOYEE".equals(role) &&
                !"DEPARTMENT_MANAGER".equals(role)) {

            throw new AccessDeniedException(
                    "Your role is not allowed to create purchase requests"
            );
        }

        if (user.getDepartment() == null ||
                user.getDepartment().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Your account must have a department"
            );
        }

        request.setRequestId(null);
        request.setRequesterEmail(user.getEmail());
        request.setRequesterName(user.getFullName());
        request.setDepartment(user.getDepartment());
        request.setStatus("PENDING");
        request.setApprovalStage("DEPARTMENT_MANAGER");

        return repository.save(request);
    }

    // Return requests according to the logged-in user's role.
    public List<PurchaseRequest> getAllRequests(String email) {

        User user = getActiveUser(email);

        switch (user.getRole()) {

            case "ADMIN":
                return repository.findAll();

            case "EMPLOYEE":
                return repository.findByRequesterEmailIgnoreCase(
                        user.getEmail()
                );

            case "DEPARTMENT_MANAGER":

                if (user.getDepartment() == null) {
                    throw new AccessDeniedException(
                            "No department is assigned to your account"
                    );
                }

                return repository.findByDepartmentIgnoreCase(
                        user.getDepartment()
                );

            case "PROCUREMENT_MANAGER":
                return repository.findByApprovalStage(
                        "PROCUREMENT_MANAGER"
                );

            default:
                throw new AccessDeniedException(
                        "Invalid user role"
                );
        }
    }

    // Check whether a user is allowed to view a particular request.
    public PurchaseRequest getRequestById(
            Long requestId,
            String email) {

        User user = getActiveUser(email);

        PurchaseRequest request = repository.findById(requestId)
                .orElseThrow(() -> new PurchaseRequestNotFoundException(
                        "Purchase request not found with ID: " + requestId
                ));

        boolean allowed = false;

        switch (user.getRole()) {

            case "ADMIN":
                allowed = true;
                break;

            case "EMPLOYEE":
                allowed = request.getRequesterEmail() != null &&
                        request.getRequesterEmail()
                                .equalsIgnoreCase(user.getEmail());
                break;

            case "DEPARTMENT_MANAGER":
                allowed = user.getDepartment() != null &&
                        request.getDepartment() != null &&
                        request.getDepartment()
                                .equalsIgnoreCase(user.getDepartment());
                break;

            case "PROCUREMENT_MANAGER":
                allowed = "PROCUREMENT_MANAGER".equals(
                        request.getApprovalStage()
                );
                break;

            default:
                allowed = false;
        }

        if (!allowed) {
            throw new AccessDeniedException(
                    "You are not allowed to view this purchase request"
            );
        }

        return request;
    }

    // Update item details without allowing identity or department changes.
    public PurchaseRequest updateRequest(
            Long requestId,
            PurchaseRequest updatedRequest,
            String currentUserEmail,
            boolean isAdmin) {

        User user = getActiveUser(currentUserEmail);

        PurchaseRequest existingRequest =
                getRequestById(requestId, currentUserEmail);

        boolean isOwner =
                existingRequest.getRequesterEmail() != null &&
                existingRequest.getRequesterEmail()
                        .equalsIgnoreCase(currentUserEmail);

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException(
                    "You are not allowed to edit this purchase request"
            );
        }

        if (!"PENDING".equals(existingRequest.getStatus()) ||
                !"DEPARTMENT_MANAGER".equals(
                        existingRequest.getApprovalStage())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only requests awaiting department approval can be edited"
            );
        }

        if (!isAdmin && !"EMPLOYEE".equals(user.getRole()) &&
                !"DEPARTMENT_MANAGER".equals(user.getRole())) {

            throw new AccessDeniedException(
                    "Your role cannot edit purchase requests"
            );
        }

        // Deliberately do not update requester name, email or department.
        existingRequest.setItemName(updatedRequest.getItemName());
        existingRequest.setCategory(updatedRequest.getCategory());
        existingRequest.setQuantity(updatedRequest.getQuantity());
        existingRequest.setEstimatedPrice(
                updatedRequest.getEstimatedPrice()
        );
        existingRequest.setJustification(
                updatedRequest.getJustification()
        );

        return repository.save(existingRequest);
    }
}
