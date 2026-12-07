package com.hireflow.recruiter.dto;

import com.hireflow.company.dto.CompanyDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecruiterProfileDto {

    private Long id;
    private Long userId;
    private String fullName;
    private String email;
    private String jobTitle;
    private String phone;
    private String department;
    private boolean isPrimaryContact;
    private CompanyDto company;
    private Instant createdAt;
    private Instant updatedAt;
}
