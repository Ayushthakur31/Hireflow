package com.hireflow.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ApplyJobRequest {

    @NotNull(message = "Job ID is required")
    private Long jobId;

    private Long resumeId;

    @Size(max = 5000, message = "Cover letter must not exceed 5000 characters")
    private String coverLetter;
}
