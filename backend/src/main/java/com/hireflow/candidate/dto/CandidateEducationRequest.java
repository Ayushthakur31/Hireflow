package com.hireflow.candidate.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CandidateEducationRequest {

    @NotBlank(message = "Institution is required")
    @Size(max = 200)
    private String institution;

    @NotBlank(message = "Degree is required")
    @Size(max = 150)
    private String degree;

    @Size(max = 150)
    private String fieldOfStudy;

    @Min(1950)
    @Max(2100)
    private Integer startYear;

    @Min(1950)
    @Max(2100)
    private Integer endYear;

    @Size(max = 40)
    private String grade;

    @Size(max = 2000)
    private String description;
}
