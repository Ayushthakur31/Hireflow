package com.hireflow.job.dto;

import com.hireflow.entity.EmploymentType;
import com.hireflow.entity.WorkMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class CreateJobRequest {

    @NotBlank(message = "Job title is required")
    @Size(min = 3, max = 180)
    private String title;

    @NotBlank(message = "Job description is required")
    @Size(max = 10000)
    private String description;

    @Size(max = 6000)
    private String responsibilities;

    @Size(max = 4000)
    private String qualifications;

    private List<@NotBlank String> requiredSkills;

    private List<@NotBlank String> preferredSkills;

    @NotNull(message = "Minimum experience is required")
    @Min(0)
    @Max(50)
    private Integer minExperienceYears = 0;

    @Min(0)
    @Max(50)
    private Integer maxExperienceYears;

    @NotNull(message = "Employment type is required")
    private EmploymentType employmentType;

    @NotNull(message = "Work mode is required")
    private WorkMode workMode = WorkMode.ONSITE;

    @NotBlank(message = "Location is required")
    @Size(max = 180)
    private String location;

    @DecimalMin(value = "0.0", message = "Minimum salary cannot be negative")
    private BigDecimal salaryMin;

    @DecimalMin(value = "0.0", message = "Maximum salary cannot be negative")
    private BigDecimal salaryMax;

    @Size(max = 10)
    private String salaryCurrency = "USD";

    @Min(1)
    @Max(1000)
    private Integer openingsCount = 1;

    private LocalDate applicationDeadline;

    private boolean publishImmediately = true;
}
