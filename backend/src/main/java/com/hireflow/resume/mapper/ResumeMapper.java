package com.hireflow.resume.mapper;

import com.hireflow.resume.dto.ResumeDto;
import com.hireflow.resume.entity.Resume;
import org.springframework.stereotype.Component;

@Component
public class ResumeMapper {

    public ResumeDto toDto(Resume resume) {
        if (resume == null) {
            return null;
        }
        return ResumeDto.builder()
                .id(resume.getId())
                .candidateId(resume.getCandidate().getId())
                .originalFilename(resume.getOriginalFilename())
                .contentType(resume.getContentType())
                .fileSizeBytes(resume.getFileSizeBytes())
                .checksumSha256(resume.getChecksumSha256())
                .isActive(resume.isActive())
                .uploadedAt(resume.getCreatedAt())
                .updatedAt(resume.getUpdatedAt())
                .build();
    }
}
