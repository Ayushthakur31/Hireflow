package com.hireflow.application.dto;

import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationStatusHistoryDto {

    private Long id;
    private ApplicationStatus fromStatus;
    private ApplicationStatus toStatus;
    private Long changedByUserId;
    private String changedByName;
    private Role changedByRole;
    private String remarks;
    private Instant changedAt;
}
