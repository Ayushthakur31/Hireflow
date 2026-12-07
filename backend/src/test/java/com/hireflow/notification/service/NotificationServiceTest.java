git add .package com.hireflow.notification.service;

import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.NotificationType;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.notification.dto.NotificationDto;
import com.hireflow.notification.entity.Notification;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.notification.mapper.NotificationMapper;
import com.hireflow.notification.repository.NotificationRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.EmailService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;

    private NotificationService notificationService;
    private User owner;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(
                notificationRepository, userRepository, new NotificationMapper(), emailService);
        owner = User.builder()
                .id(10L).email("owner@test.com").fullName("Owner").passwordHash("h")
                .role(Role.CANDIDATE).accountStatus(AccountStatus.ACTIVE).build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createFromEvent_skipsDuplicateWithinWindow() {
        NotificationEvent event = NotificationEvent.builder()
                .recipientUserId(10L)
                .type(NotificationType.APPLICATION_SUBMITTED)
                .title("Applied")
                .message("Msg")
                .referenceType("APPLICATION")
                .referenceId(5L)
                .build();
        when(notificationRepository.existsByRecipientIdAndTypeAndReferenceTypeAndReferenceIdAndTitleAndCreatedAtAfter(
                eq(10L), eq(NotificationType.APPLICATION_SUBMITTED), eq("APPLICATION"), eq(5L), eq("Applied"), any()))
                .thenReturn(true);

        notificationService.createFromEvent(event);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void createFromEvent_persistsNotificationWhenEmailUnavailable() {
        NotificationEvent event = NotificationEvent.builder()
                .recipientUserId(10L)
                .recipientEmail("owner@test.com")
                .type(NotificationType.APPLICATION_SUBMITTED)
                .title("Applied")
                .message("Application received")
                .referenceType("APPLICATION")
                .referenceId(5L)
                .sendEmail(true)
                .build();
        when(notificationRepository.existsByRecipientIdAndTypeAndReferenceTypeAndReferenceIdAndTitleAndCreatedAtAfter(
                eq(10L), eq(NotificationType.APPLICATION_SUBMITTED), eq("APPLICATION"), eq(5L), eq("Applied"), any()))
                .thenReturn(false);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));
        when(emailService.sendNotificationEmail("owner@test.com", "[HireFlow] Applied", "Application received"))
                .thenReturn(false);

        notificationService.createFromEvent(event);

        verify(notificationRepository).save(argThat(saved ->
                saved.getRecipient().equals(owner)
                        && !saved.isEmailDispatched()
                        && "Applied".equals(saved.getTitle())));
    }

    @Test
    void markAsRead_owner_succeeds() {
        UserPrincipal principal = new UserPrincipal(owner);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        Notification notif = Notification.builder()
                .id(1L).recipient(owner).type(NotificationType.APPLICATION_SHORTLISTED)
                .title("Shortlisted").message("Congrats").isRead(false).build();
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notif));
        when(notificationRepository.save(any())).thenReturn(notif);

        NotificationDto dto = notificationService.markAsRead(1L);

        assertThat(dto.isRead()).isTrue();
        assertThat(dto.getReadAt()).isNotNull();
    }

    @Test
    void deleteNotification_otherUser_throwsForbidden() {
        User other = User.builder().id(99L).email("other@test.com").fullName("Other").passwordHash("h")
                .role(Role.CANDIDATE).accountStatus(AccountStatus.ACTIVE).build();
        UserPrincipal principal = new UserPrincipal(other);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        Notification notif = Notification.builder()
                .id(2L).recipient(owner).type(NotificationType.INTERVIEW_SCHEDULED)
                .title("Interview").message("Msg").build();
        when(notificationRepository.findById(2L)).thenReturn(Optional.of(notif));

        assertThatThrownBy(() -> notificationService.deleteNotification(2L))
                .isInstanceOf(ForbiddenException.class);
        verify(notificationRepository, never()).delete(any());
    }
}
