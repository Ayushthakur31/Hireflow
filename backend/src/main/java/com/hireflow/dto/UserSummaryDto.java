package com.hireflow.dto;

import com.hireflow.entity.AccountStatus;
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
public class UserSummaryDto {

    private Long id;
    private String email;
    private String fullName;
    private Role role;
    private AccountStatus accountStatus;
    private Instant createdAt;
}
