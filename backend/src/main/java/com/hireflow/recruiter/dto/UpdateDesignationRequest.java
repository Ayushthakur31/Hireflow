package com.hireflow.recruiter.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateDesignationRequest {

    @Size(max = 120, message = "Job title must not exceed 120 characters")
    private String jobTitle;

    @Size(max = 100, message = "Department must not exceed 100 characters")
    private String department;
}
