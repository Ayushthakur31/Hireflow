package com.hireflow.ai.dto;

import com.hireflow.entity.EmploymentType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class GenerateJobDescriptionRequest {

    @NotBlank(message = "Job title is required")
    @Size(max = 180)
    private String jobTitle;

    private List<@NotBlank String> requiredSkills;

    @Min(0)
    @Max(40)
    private Integer minExperienceYears = 0;

    @Size(max = 180)
    private String location;

    @NotNull(message = "Employment type is required")
    private EmploymentType employmentType = EmploymentType.FULL_TIME;
}
