package com.hireflow.recruiter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RecruiterProfileRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 150)
    private String fullName;

    @Size(max = 120)
    private String jobTitle;

    @Size(max = 30)
    private String phone;

    @Size(max = 100)
    private String department;

    private Long companyId;
}
