package com.hireflow.notification.repository;

import com.hireflow.entity.NotificationType;
import com.hireflow.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientUserId, Pageable pageable);

    List<Notification> findByRecipientIdAndIsReadFalseOrderByCreatedAtDescIdDesc(Long recipientUserId);

    long countByRecipientIdAndIsReadFalse(Long recipientUserId);

    boolean existsByRecipientIdAndTypeAndReferenceTypeAndReferenceIdAndTitleAndCreatedAtAfter(
            Long recipientUserId,
            NotificationType type,
            String referenceType,
            Long referenceId,
            String title,
            Instant since);

    @Modifying
    @Query("update Notification n set n.isRead = true, n.readAt = :readAt where n.recipient.id = :userId and n.isRead = false")
    int markAllAsReadByRecipientId(@Param("userId") Long userId, @Param("readAt") Instant readAt);
}
