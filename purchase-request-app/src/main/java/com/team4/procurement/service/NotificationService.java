
package com.team4.procurement.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.dto.NotificationResponse;
import com.team4.procurement.entity.Notification;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.NotificationRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(
            Authentication authentication) {

        User user = getActiveUser(authentication);

        return notificationRepository
            .findTop30ByRecipient_UserIdOrderByCreatedAtDesc(user.getUserId())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getAdminActivityHistory(Authentication authentication) {
        User user = getActiveUser(authentication);
        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new org.springframework.security.access.AccessDeniedException(
                "Only Admin can view the activity log");
        }
        return notificationRepository
            .findByRecipient_UserIdOrderByCreatedAtDesc(user.getUserId())
            .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Authentication authentication) {
        User user = getActiveUser(authentication);

        return notificationRepository
            .countByRecipient_UserIdAndReadAtIsNull(user.getUserId());
    }

    @Transactional
    public void markAsRead(
            Long notificationId,
            Authentication authentication) {

        User user = getActiveUser(authentication);

        Notification notification = notificationRepository
            .findByNotificationIdAndRecipient_UserId(
                notificationId, user.getUserId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Notification not found"
            ));

        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
        }
    }

    @Transactional
    public void markAllAsRead(Authentication authentication) {
        User user = getActiveUser(authentication);

        List<Notification> unreadNotifications =
            notificationRepository
                .findByRecipient_UserIdAndReadAtIsNull(user.getUserId());

        LocalDateTime now = LocalDateTime.now();

        unreadNotifications.forEach(notification ->
            notification.setReadAt(now)
        );
    }

    @Transactional
    public void notifyUser(
            Long recipientUserId,
            String title,
            String message,
            String type,
            String targetPage,
            Long targetId) {

        userRepository.findById(recipientUserId).ifPresent(user -> {
            if ("ACTIVE".equalsIgnoreCase(user.getStatus())) {
                saveNotification(
                    user, title, message, type, targetPage, targetId
                );
            }
        });
    }

    @Transactional
    public void notifyEmail(
            String recipientEmail,
            String title,
            String message,
            String type,
            String targetPage,
            Long targetId) {

        if (recipientEmail == null || recipientEmail.isBlank()) {
            return;
        }

        userRepository.findByEmail(recipientEmail.trim())
            .filter(user -> "ACTIVE".equalsIgnoreCase(user.getStatus()))
            .ifPresent(user -> saveNotification(
                user, title, message, type, targetPage, targetId
            ));
    }

    @Transactional
    public void notifyDepartmentManagers(
            String department,
            String title,
            String message,
            String type,
            String targetPage,
            Long targetId) {

        if (department == null || department.isBlank()) {
            return;
        }

        List<User> managers =
            userRepository.findByRoleAndDepartmentIgnoreCaseAndStatus(
                "DEPARTMENT_MANAGER", department, "ACTIVE"
            );

        managers.forEach(user -> saveNotification(
            user, title, message, type, targetPage, targetId
        ));
    }

    @Transactional
    public void notifyAllAdmins(
            String title,
            String message,
            String type,
            String targetPage,
            Long targetId) {

        List<User> admins =
            userRepository.findByRoleAndStatus("ADMIN", "ACTIVE");

        admins.forEach(user -> saveNotification(
            user, title, message, type, targetPage, targetId
        ));
    }

    private void saveNotification(
            User recipient,
            String title,
            String message,
            String type,
            String targetPage,
            Long targetId) {

        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setTargetPage(targetPage);
        notification.setTargetId(targetId);

        notificationRepository.save(notification);
    }

    private User getActiveUser(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "User account not found"
            ));

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Your account is not active"
            );
        }

        return user;
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
            notification.getNotificationId(),
            notification.getTitle(),
            notification.getMessage(),
            notification.getType(),
            notification.getTargetPage(),
            notification.getTargetId(),
            notification.getReadAt() == null,
            notification.getCreatedAt()
        );
    }
    public void notifyAllProcurementManagers(
        String title,
        String message,
        String type,
        String targetPage,
        Long targetId) {

        userRepository.findByRoleAndStatus(
                "PROCUREMENT_MANAGER", "ACTIVE"
        ).forEach(user -> saveNotification(
                user, title, message, type, targetPage, targetId
        ));
    }
}
