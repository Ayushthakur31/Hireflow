package com.hireflow.recruiter.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssociateCompanyRequest {

    @NotNull(message = "Company ID is required")
    private Long companyId;
}
