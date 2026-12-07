package com.hireflow.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CandidateExperienceRequest {

    @NotBlank(message = "Company name is required")
    @Size(max = 180)
    private String companyName;

    @NotBlank(message = "Job title is required")
    @Size(max = 150)
    private String jobTitle;

    @Size(max = 150)
    private String location;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    private LocalDate endDate;

    private boolean isCurrent = false;

    @Size(max = 3000)
    private String description;
}
