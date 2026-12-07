package com.hireflow.job.dto;

import com.hireflow.entity.EmploymentType;
import com.hireflow.entity.WorkMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class UpdateJobRequest {

    @Size(min = 3, max = 180)
    private String title;

    @Size(max = 10000)
    private String description;

    @Size(max = 6000)
    private String responsibilities;

    @Size(max = 4000)
    private String qualifications;

    private List<String> requiredSkills;

    private List<String> preferredSkills;

    @Min(0)
    @Max(50)
    private Integer minExperienceYears;

    @Min(0)
    @Max(50)
    private Integer maxExperienceYears;

    private EmploymentType employmentType;

    private WorkMode workMode;

    @Size(max = 180)
    private String location;

    @DecimalMin(value = "0.0", message = "Minimum salary cannot be negative")
    private BigDecimal salaryMin;

    @DecimalMin(value = "0.0", message = "Maximum salary cannot be negative")
    private BigDecimal salaryMax;

    @Size(max = 10)
    private String salaryCurrency;

    @Min(1)
    @Max(1000)
    private Integer openingsCount;

    private LocalDate applicationDeadline;
}
