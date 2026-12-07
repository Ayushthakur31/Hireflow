package com.hireflow.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CandidateProjectRequest {

    @NotBlank(message = "Project title is required")
    @Size(max = 180)
    private String title;

    @Size(max = 300)
    private String techStack;

    @Size(max = 3000)
    private String description;

    @Size(max = 350)
    private String projectUrl;

    private LocalDate startDate;

    private LocalDate endDate;
}
