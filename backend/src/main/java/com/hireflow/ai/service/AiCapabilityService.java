package com.hireflow.ai.service;

import com.hireflow.ai.config.AiProperties;
import com.hireflow.ai.dto.AiCapabilitiesDto;
import com.hireflow.ai.provider.AiTextGeneratorProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiCapabilityService {

    private final AiProperties aiProperties;
    private final AiTextGeneratorProvider aiProvider;

    public AiCapabilitiesDto getCapabilities() {
        return AiCapabilitiesDto.builder()
                .aiEnabled(aiProperties.isEnabled())
                .externalLlmConfigured(aiProvider.isConfigured())
                .activeProvider(aiProvider.getProviderName())
                .activeModel(aiProvider.getModelName())
                .advisoryOnly(true)
                .protectedAttributesExcluded(true)
                .features(List.of(
                        "RESUME_PARSING_PDF_DOCX",
                        "RESUME_JOB_MATCHING",
                        "EXPLAINABLE_CANDIDATE_RANKING",
                        "JOB_DESCRIPTION_GENERATOR",
                        "INTERVIEW_QUESTION_GENERATOR"))
                .springAiReadyNote("Provider abstraction (AiTextGeneratorProvider) supports seamless swap to Spring AI + pgvector RAG.")
                .build();
    }
}
