package com.hireflow.company.dto;

import com.hireflow.entity.CompanyVerificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyVerificationDto {
    private Long companyId;
    private String companyName;
    private CompanyVerificationStatus verificationStatus;
    private Instant verifiedAt;
}
