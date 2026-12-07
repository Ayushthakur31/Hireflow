package com.hireflow.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiCapabilitiesDto {
    private boolean aiEnabled;
    private boolean externalLlmConfigured;
    private String activeProvider;
    private String activeModel;
    private boolean advisoryOnly;
    private boolean protectedAttributesExcluded;
    private List<String> features;
    private String springAiReadyNote;
}
