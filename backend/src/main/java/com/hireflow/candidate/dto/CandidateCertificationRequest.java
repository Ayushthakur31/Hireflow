package com.hireflow.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CandidateCertificationRequest {

    @NotBlank(message = "Certification name is required")
    @Size(max = 180)
    private String name;

    @NotBlank(message = "Issuing organization is required")
    @Size(max = 180)
    private String issuingOrganization;

    private LocalDate issueDate;

    private LocalDate expiryDate;

    @Size(max = 120)
    private String credentialId;

    @Size(max = 350)
    private String credentialUrl;
}
