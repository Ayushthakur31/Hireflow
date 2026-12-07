package com.hireflow.notification.event;

import com.hireflow.entity.NotificationType;
import lombok.Builder;
import lombok.Getter;

/**
 * Decoupled domain event published inside transactional services and handled asynchronously after commit.
 */
@Getter
@Builder
public class NotificationEvent {
    private final Long recipientUserId;
    private final String recipientEmail;
    private final String recipientName;
    private final NotificationType type;
    private final String title;
    private final String message;
    private final String referenceType;
    private final Long referenceId;
    private final boolean sendEmail;
}
