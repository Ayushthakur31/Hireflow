package com.hireflow.notification.service;

import com.hireflow.dto.PagedResponse;
import com.hireflow.entity.User;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.notification.dto.NotificationDto;
import com.hireflow.notification.entity.Notification;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.notification.mapper.NotificationMapper;
import com.hireflow.notification.repository.NotificationRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.SecurityUtils;
import com.hireflow.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;
    private final EmailService emailService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createFromEvent(NotificationEvent event) {
        if (event == null || event.getRecipientUserId() == null) {
            return;
        }

        // Prevent duplicate notifications fired within 5 seconds for the same event
        Instant dedupWindowStart = Instant.now().minus(5, ChronoUnit.SECONDS);
        boolean duplicate = notificationRepository
                .existsByRecipientIdAndTypeAndReferenceTypeAndReferenceIdAndTitleAndCreatedAtAfter(
                        event.getRecipientUserId(),
                        event.getType(),
                        event.getReferenceType(),
                        event.getReferenceId(),
                        event.getTitle(),
                        dedupWindowStart);
        if (duplicate) {
            log.debug("Skipped duplicate notification event {} for user {}", event.getType(), event.getRecipientUserId());
            return;
        }

        User recipient = userRepository.findById(event.getRecipientUserId()).orElse(null);
        if (recipient == null) {
            return;
        }

        boolean emailSent = false;
        if (event.isSendEmail()) {
            String targetEmail = event.getRecipientEmail() != null ? event.getRecipientEmail() : recipient.getEmail();
            emailSent = emailService.sendNotificationEmail(targetEmail, "[HireFlow] " + event.getTitle(), event.getMessage());
        }

        Notification notification = Notification.builder()
                .recipient(recipient)
                .type(event.getType())
                .title(event.getTitle())
                .message(event.getMessage())
                .referenceType(event.getReferenceType())
                .referenceId(event.getReferenceId())
                .isRead(false)
                .emailDispatched(emailSent)
                .createdAt(Instant.now())
                .build();
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getMyNotifications(Pageable pageable) {
        Long userId = SecurityUtils.getCurrentUserId();
        Page<Notification> page = notificationRepository.findByRecipientIdOrderByCreatedAtDescIdDesc(userId, pageable);
        return PagedResponse.from(page.map(notificationMapper::toDto));
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyUnreadNotifications() {
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.findByRecipientIdAndIsReadFalseOrderByCreatedAtDescIdDesc(userId)
                .stream()
                .map(notificationMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount() {
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.countByRecipientIdAndIsReadFalse(userId);
    }

    @Transactional
    public NotificationDto markAsRead(Long id) {
        Notification notification = findOwnedNotificationOrThrow(id);
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return notificationMapper.toDto(notification);
    }

    @Transactional
    public int markAllAsRead() {
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.markAllAsReadByRecipientId(userId, Instant.now());
    }

    @Transactional
    public void deleteNotification(Long id) {
        Notification notification = findOwnedNotificationOrThrow(id);
        notificationRepository.delete(notification);
    }

    private Notification findOwnedNotificationOrThrow(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (!notification.getRecipient().getId().equals(currentUserId)) {
            throw new ForbiddenException("You are not authorized to access or modify this notification");
        }
        return notification;
    }
}
