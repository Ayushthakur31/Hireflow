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
public class GeneratedInterviewQuestionsDto {
    private Long jobId;
    private String jobTitle;
    private Long candidateId;
    private List<String> technicalQuestions;
    private List<String> behavioralQuestions;
    private List<String> problemSolvingQuestions;
    private List<String> situationalQuestions;
    private boolean aiGenerated;
    private String provider;
    private String model;
    private String fallbackReason;
}
