package com.hireflow.notification.mapper;

import com.hireflow.notification.dto.NotificationDto;
import com.hireflow.notification.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationDto toDto(Notification notification) {
        if (notification == null) {
            return null;
        }
        return NotificationDto.builder()
                .id(notification.getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .referenceType(notification.getReferenceType())
                .referenceId(notification.getReferenceId())
                .isRead(notification.isRead())
                .readAt(notification.getReadAt())
                .emailDispatched(notification.isEmailDispatched())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
