package com.hireflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminAuditLogDto {
    private Long id;
    private Long adminUserId;
    private String adminEmail;
    private String action;
    private String targetType;
    private Long targetId;
    private String remarks;
    private Instant createdAt;
}
