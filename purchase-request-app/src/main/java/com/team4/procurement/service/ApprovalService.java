
package com.team4.procurement.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.dto.ApprovalDecisionRequest;
import com.team4.procurement.entity.Approval;
import com.team4.procurement.entity.PurchaseRequest;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.ApprovalRepository;
import com.team4.procurement.repository.PurchaseRequestRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class ApprovalService {

    private final ApprovalRepository approvalRepository;
    private final PurchaseRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AutomaticProcurementService automaticProcurementService;

    public ApprovalService(
            ApprovalRepository approvalRepository,
            PurchaseRequestRepository requestRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AutomaticProcurementService automaticProcurementService) {

        this.approvalRepository = approvalRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.automaticProcurementService = automaticProcurementService;
    }

    @Transactional
    public Approval processDecision(
            Long requestId,
            ApprovalDecisionRequest decisionRequest,
            Authentication authentication) {

        User approver = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        if (!"ACTIVE".equals(approver.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Inactive users cannot approve requests");
        }

        String role = approver.getRole();

        if (!"DEPARTMENT_MANAGER".equals(role)
                && !"PROCUREMENT_MANAGER".equals(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorised to approve requests");
        }

        PurchaseRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Purchase request not found"));

        if (!"PENDING".equals(request.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This request is no longer pending");
        }

        String decision = decisionRequest.getDecision()
                .trim().toUpperCase(Locale.ROOT);

        if (!decision.equals("APPROVED")
                && !decision.equals("REJECTED")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Decision must be APPROVED or REJECTED");
        }

        String comments = decisionRequest.getComments();

        if ("REJECTED".equals(decision)
                && (comments == null || comments.trim().isEmpty())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A reason is required when rejecting a request");
        }

        String stage = request.getApprovalStage();
        String newStatus = request.getStatus();
        String newApprovalStage;

        if ("DEPARTMENT_MANAGER".equals(stage)) {

            if (!"DEPARTMENT_MANAGER".equals(role)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Only the Department Manager can perform the first approval");
            }

            if (approver.getDepartment() == null
                    || request.getDepartment() == null
                    || !approver.getDepartment()
                            .equalsIgnoreCase(request.getDepartment())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only approve requests from your department");
            }

            if ("APPROVED".equals(decision)) {
                newApprovalStage = "PROCUREMENT_MANAGER";
            } else {
                newStatus = "REJECTED";
                newApprovalStage = "COMPLETED";
            }

        } else if ("PROCUREMENT_MANAGER".equals(stage)) {

            if (!"PROCUREMENT_MANAGER".equals(role)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Only the Procurement Manager can perform the final approval");
            }

            newStatus = "APPROVED".equals(decision)
                    ? "APPROVED"
                    : "REJECTED";

            newApprovalStage = "COMPLETED";

        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid approval stage");
        }

        int updated = requestRepository.updateApprovalStatus(
                requestId,
                newStatus,
                newApprovalStage,
                LocalDateTime.now()
        );

        if (updated != 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The request could not be updated. Please refresh and try again.");
        }

        // The bulk update clears the persistence context.
        // Update this detached object for the notification logic below.
        request.setStatus(newStatus);
        request.setApprovalStage(newApprovalStage);

        Approval approval = new Approval();
        approval.setRequestId(request.getRequestId());
        approval.setApproverName(approver.getFullName());
        approval.setApproverEmail(approver.getEmail());
        approval.setApproverRole(role);
        approval.setDecision(decision);
        approval.setComments(comments);

        Approval savedApproval = approvalRepository.save(approval);

        String requesterEmail = request.getRequesterEmail();

        String decisionMessage = "Your purchase request PR-" +
                String.format(Locale.ROOT, "%04d", request.getRequestNumber()) +
                " was " + decision.toLowerCase(Locale.ROOT) +
                " by " + approver.getFullName() + ".";

        notificationService.notifyEmail(
                requesterEmail,
                "Purchase request " + decision.toLowerCase(Locale.ROOT),
                decisionMessage,
                "APPROVAL",
                "TRACK_REQUESTS",
                request.getRequestId()
        );

        if ("DEPARTMENT_MANAGER".equals(role)
                && "APPROVED".equals(decision)) {

            notificationService.notifyAllProcurementManagers(
                    "Request awaiting procurement approval",
                    "Purchase request PR-" +
                            String.format(Locale.ROOT, "%04d", request.getRequestNumber()) +
                            " has received department approval.",
                    "APPROVAL",
                    "PROCUREMENT_REQUESTS",
                    request.getRequestId()
            );
        }

        if ("PROCUREMENT_MANAGER".equals(role)) {

            notificationService.notifyDepartmentManagers(
                    request.getDepartment(),
                    "Procurement decision recorded",
                    "Purchase request PR-" +
                            String.format(Locale.ROOT, "%04d", request.getRequestNumber()) +
                            " was " + decision.toLowerCase(Locale.ROOT) +
                            " by Procurement.",
                    "APPROVAL",
                    "DEPARTMENT_REQUESTS",
                    request.getRequestId()
            );
        }

        notificationService.notifyAllAdmins(
                "Purchase request " + decision.toLowerCase(Locale.ROOT),
                "Purchase request PR-" +
                        String.format(Locale.ROOT, "%04d", request.getRequestNumber()) +
                        " from " + request.getDepartment() +
                        " was " + decision.toLowerCase(Locale.ROOT) +
                        " by " + approver.getFullName() +
                        " (" + role.replace("_", " ") + ").",
                "APPROVAL",
                "PURCHASE_REQUESTS",
                request.getRequestId()
        );

        if ("PROCUREMENT_MANAGER".equals(role)
                && "APPROVED".equals(decision)) {

            automaticProcurementService.sourceAndCreateOrder(
                    request.getRequestId(),
                    approver.getEmail()
            );
        }

        return savedApproval;
    }

    public List<Approval> getApprovalHistory(
            Long requestId,
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        if (!"ACTIVE".equals(user.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Inactive users cannot view approval history");
        }

        PurchaseRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Purchase request not found"));

        String role = user.getRole();
        boolean allowed = false;

        if ("ADMIN".equals(role)) {
            allowed = true;

        } else if ("EMPLOYEE".equals(role)) {
            allowed = request.getRequesterEmail() != null
                    && request.getRequesterEmail()
                            .equalsIgnoreCase(user.getEmail());

        } else if ("DEPARTMENT_MANAGER".equals(role)) {
            allowed = user.getDepartment() != null
                    && user.getDepartment()
                            .equalsIgnoreCase(request.getDepartment());

        } else if ("PROCUREMENT_MANAGER".equals(role)) {

            allowed = "PROCUREMENT_MANAGER".equals(
                    request.getApprovalStage());

            if (!allowed && "COMPLETED".equals(request.getApprovalStage())) {
                List<Approval> history =
                        approvalRepository.findByRequestIdOrderByActionAtAsc(requestId);

                allowed = history.stream().anyMatch(approval ->
                        "PROCUREMENT_MANAGER".equals(approval.getApproverRole()));
            }
        }

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorised to view this approval history");
        }

        return approvalRepository.findByRequestIdOrderByActionAtAsc(requestId);
    }
}
