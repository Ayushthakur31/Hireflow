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
public class CompanyDto {
    private Long id;
    private String name;
    private String slug;
    private String industry;
    private String companySize;
    private String website;
    private String headquarters;
    private String description;
    private String logoUrl;
    private CompanyVerificationStatus verificationStatus;
    private Instant verifiedAt;
    private Instant createdAt;
}
