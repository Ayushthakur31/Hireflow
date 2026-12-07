package com.hireflow.ai.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiGenerationResult {
    private boolean aiGenerated;
    private String provider;
    private String model;
    private String content;
    private String fallbackReason;
}
