package com.hireflow.candidate.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateCandidateProfileRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 150)
    private String fullName;

    @Size(max = 30)
    private String phone;

    @Size(max = 180)
    private String location;

    @Size(max = 220)
    private String headline;

    @Size(max = 4000)
    private String summary;

    @Min(0)
    @Max(60)
    private Integer totalExperienceYears;

    @Size(max = 300)
    private String linkedinUrl;

    @Size(max = 300)
    private String githubUrl;

    @Size(max = 300)
    private String portfolioUrl;
}
