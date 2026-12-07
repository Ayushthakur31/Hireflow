package com.hireflow.candidate.dto;

import com.hireflow.entity.SkillProficiency;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateProfileDto {

    private Long id;
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String location;
    private String headline;
    private String summary;
    private Integer totalExperienceYears;
    private String linkedinUrl;
    private String githubUrl;
    private String portfolioUrl;
    private Long activeResumeId;
    private Instant createdAt;
    private Instant updatedAt;
    private List<SkillItemDto> skills;
    private List<EducationItemDto> education;
    private List<ExperienceItemDto> experience;
    private List<ProjectItemDto> projects;
    private List<CertificationItemDto> certifications;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillItemDto {
        private Long id;
        private String skillName;
        private SkillProficiency proficiencyLevel;
        private Integer yearsOfExperience;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EducationItemDto {
        private Long id;
        private String institution;
        private String degree;
        private String fieldOfStudy;
        private Integer startYear;
        private Integer endYear;
        private String grade;
        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExperienceItemDto {
        private Long id;
        private String companyName;
        private String jobTitle;
        private String location;
        private LocalDate startDate;
        private LocalDate endDate;
        private boolean isCurrent;
        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectItemDto {
        private Long id;
        private String title;
        private String techStack;
        private String description;
        private String projectUrl;
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CertificationItemDto {
        private Long id;
        private String name;
        private String issuingOrganization;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private String credentialId;
        private String credentialUrl;
    }
}
