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
public class GeneratedJobDescriptionDto {
    private String jobTitle;
    private String overview;
    private List<String> responsibilities;
    private List<String> requiredQualifications;
    private List<String> preferredQualifications;
    private List<String> skills;
    private boolean editableBeforePublish;
    private boolean aiGenerated;
    private String provider;
    private String model;
    private String fallbackReason;
}
