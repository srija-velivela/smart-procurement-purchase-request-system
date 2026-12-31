
package com.team4.procurement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.team4.procurement.entity.Notification;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findTop30ByRecipient_UserIdOrderByCreatedAtDesc(
        Long userId
    );

    List<Notification> findByRecipient_UserIdOrderByCreatedAtDesc(Long userId);

    List<Notification> findByRecipient_UserIdAndReadAtIsNull(
        Long userId
    );

    Optional<Notification> findByNotificationIdAndRecipient_UserId(
        Long notificationId,
        Long userId
    );

    long countByRecipient_UserIdAndReadAtIsNull(Long userId);
}
