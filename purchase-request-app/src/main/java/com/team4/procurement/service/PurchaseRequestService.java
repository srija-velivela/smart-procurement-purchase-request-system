
package com.team4.procurement.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.PurchaseRequestNotFoundException;
import com.team4.procurement.entity.Approval;
import com.team4.procurement.entity.PurchaseRequest;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.ApprovalRepository;
import com.team4.procurement.repository.PurchaseRequestRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository repository;
    private final UserRepository userRepository;
    private final ApprovalRepository approvalRepository;
    private final NotificationService notificationService;
    public PurchaseRequestService(
            PurchaseRequestRepository repository,
            UserRepository userRepository,
            ApprovalRepository approvalRepository,NotificationService notificationService) {

        this.repository = repository;
        this.userRepository = userRepository;
        this.approvalRepository = approvalRepository;
        this.notificationService = notificationService;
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

    // Check whether the Procurement Manager has already
    // made a decision on this request.
    private boolean hasProcurementManagerDecision(Long requestId) {

        List<Approval> history =
                approvalRepository.findByRequestIdOrderByActionAtAsc(
                        requestId
                );

        return history.stream().anyMatch(approval ->
                "PROCUREMENT_MANAGER".equals(
                        approval.getApproverRole()
                )
        );
    }

    // Return all requests that reached the Procurement Manager,
    // including pending, approved and rejected requests.
    private List<PurchaseRequest> getProcurementManagerRequests() {

        Map<Long, PurchaseRequest> requests = new LinkedHashMap<>();

        // Requests currently waiting for Procurement Manager approval.
        List<PurchaseRequest> pendingRequests =
                repository.findByApprovalStage("PROCUREMENT_MANAGER");

        for (PurchaseRequest request : pendingRequests) {
            requests.put(request.getRequestId(), request);
        }

        // Find all decisions made by Procurement Managers.
        List<Approval> procurementDecisions =
                approvalRepository.findByApproverRole(
                        "PROCUREMENT_MANAGER"
                );

        for (Approval approval : procurementDecisions) {

            Long requestId = approval.getRequestId();

            if (requestId == null || requests.containsKey(requestId)) {
                continue;
            }

            repository.findById(requestId).ifPresent(request -> {

                if ("COMPLETED".equals(request.getApprovalStage())) {
                    requests.put(requestId, request);
                }
            });
        }

        List<PurchaseRequest> result =
                new ArrayList<>(requests.values());

        // Show the newest requests first.
        result.sort(
                Comparator.comparing(
                        PurchaseRequest::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        return result;
    }

    // Create a request using the logged-in user's identity.
    @Transactional
    public synchronized PurchaseRequest createRequest(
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
        // requestId is the internal database key; requestNumber is the user-facing PR sequence.
        // Generate the next business number independently so TiDB internal IDs are never displayed.
        Long lastRequestNumber = repository.findMaximumRequestNumber();
        request.setRequestNumber((lastRequestNumber == null ? 0L : lastRequestNumber) + 1L);
        request.setRequesterEmail(user.getEmail());
        request.setRequesterName(user.getFullName());
        request.setDepartment(user.getDepartment());
        request.setStatus("PENDING");
        request.setApprovalStage("DEPARTMENT_MANAGER");
        request.setSourcingStatus("AWAITING_APPROVAL");

        PurchaseRequest savedRequest = repository.save(request);

        notificationService.notifyDepartmentManagers(
                savedRequest.getDepartment(),
                "New purchase request",
                savedRequest.getRequesterName() + " submitted purchase request PR-" +
                        String.format(java.util.Locale.ROOT, "%04d", savedRequest.getRequestNumber()) + ".",
                "REQUEST",
                "PURCHASE_REQUESTS",
                savedRequest.getRequestId()
        );
        notificationService.notifyAllAdmins(
                "New purchase request",
                savedRequest.getRequesterName() +
                        " from " + savedRequest.getDepartment() +
                        " submitted purchase request PR-" +
                        String.format(java.util.Locale.ROOT, "%04d", savedRequest.getRequestNumber()) + ".",
                "REQUEST",
                "PURCHASE_REQUESTS",
                savedRequest.getRequestId()
        );
        return savedRequest;  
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
                return getProcurementManagerRequests();

            case "SUPPLIER":
                return List.of();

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

                // Can view requests awaiting procurement approval
                // or requests on which they have already acted.
                allowed =
                        "PROCUREMENT_MANAGER".equals(
                                request.getApprovalStage()
                        ) ||
                        ("COMPLETED".equals(
                                request.getApprovalStage()
                        ) && hasProcurementManagerDecision(requestId));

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
        existingRequest.setRequiredDeliveryDate(
                updatedRequest.getRequiredDeliveryDate()
        );

        return repository.save(existingRequest);
    }
}
