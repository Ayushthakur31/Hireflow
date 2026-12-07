package com.hireflow.ai.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ResumeMatchRequest {

    @NotNull(message = "Job ID is required")
    private Long jobId;

    private Long candidateId;

    private Long resumeId;
}
