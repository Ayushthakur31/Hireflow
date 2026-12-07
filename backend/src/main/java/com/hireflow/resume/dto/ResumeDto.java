package com.hireflow.resume.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeDto {

    private Long id;
    private Long candidateId;
    private String originalFilename;
    private String contentType;
    private Long fileSizeBytes;
    private String checksumSha256;
    private boolean isActive;
    private Instant uploadedAt;
    private Instant updatedAt;
}
