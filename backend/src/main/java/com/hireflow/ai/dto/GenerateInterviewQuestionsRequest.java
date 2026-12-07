package com.hireflow.ai.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class GenerateInterviewQuestionsRequest {

    @NotNull(message = "Job ID is required")
    private Long jobId;

    private Long candidateId;

    private List<String> focusSkills;
}
