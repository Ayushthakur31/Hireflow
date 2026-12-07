package com.hireflow.candidate.mapper;

import com.hireflow.candidate.dto.CandidateProfileDto;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.entity.CandidateCertification;
import com.hireflow.candidate.entity.CandidateEducation;
import com.hireflow.candidate.entity.CandidateExperience;
import com.hireflow.candidate.entity.CandidateProject;
import com.hireflow.candidate.entity.CandidateSkill;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CandidateMapper {

    public CandidateProfileDto toDto(
            Candidate candidate,
            List<CandidateSkill> skills,
            List<CandidateEducation> education,
            List<CandidateExperience> experience,
            List<CandidateProject> projects,
            List<CandidateCertification> certifications) {
        return CandidateProfileDto.builder()
                .id(candidate.getId())
                .userId(candidate.getUser().getId())
                .fullName(candidate.getUser().getFullName())
                .email(candidate.getUser().getEmail())
                .phone(candidate.getPhone())
                .location(candidate.getLocation())
                .headline(candidate.getHeadline())
                .summary(candidate.getSummary())
                .totalExperienceYears(candidate.getTotalExperienceYears())
                .linkedinUrl(candidate.getLinkedinUrl())
                .githubUrl(candidate.getGithubUrl())
                .portfolioUrl(candidate.getPortfolioUrl())
                .activeResumeId(candidate.getActiveResumeId())
                .createdAt(candidate.getCreatedAt())
                .updatedAt(candidate.getUpdatedAt())
                .skills(skills.stream().map(this::toSkillDto).toList())
                .education(education.stream().map(this::toEducationDto).toList())
                .experience(experience.stream().map(this::toExperienceDto).toList())
                .projects(projects.stream().map(this::toProjectDto).toList())
                .certifications(certifications.stream().map(this::toCertificationDto).toList())
                .build();
    }

    public CandidateProfileDto.SkillItemDto toSkillDto(CandidateSkill cs) {
        return CandidateProfileDto.SkillItemDto.builder()
                .id(cs.getId())
                .skillName(cs.getSkill().getName())
                .proficiencyLevel(cs.getProficiencyLevel())
                .yearsOfExperience(cs.getYearsOfExperience())
                .build();
    }

    public CandidateProfileDto.EducationItemDto toEducationDto(CandidateEducation edu) {
        return CandidateProfileDto.EducationItemDto.builder()
                .id(edu.getId())
                .institution(edu.getInstitution())
                .degree(edu.getDegree())
                .fieldOfStudy(edu.getFieldOfStudy())
                .startYear(edu.getStartYear())
                .endYear(edu.getEndYear())
                .grade(edu.getGrade())
                .description(edu.getDescription())
                .build();
    }

    public CandidateProfileDto.ExperienceItemDto toExperienceDto(CandidateExperience exp) {
        return CandidateProfileDto.ExperienceItemDto.builder()
                .id(exp.getId())
                .companyName(exp.getCompanyName())
                .jobTitle(exp.getJobTitle())
                .location(exp.getLocation())
                .startDate(exp.getStartDate())
                .endDate(exp.getEndDate())
                .isCurrent(exp.isCurrent())
                .description(exp.getDescription())
                .build();
    }

    public CandidateProfileDto.ProjectItemDto toProjectDto(CandidateProject proj) {
        return CandidateProfileDto.ProjectItemDto.builder()
                .id(proj.getId())
                .title(proj.getTitle())
                .techStack(proj.getTechStack())
                .description(proj.getDescription())
                .projectUrl(proj.getProjectUrl())
                .startDate(proj.getStartDate())
                .endDate(proj.getEndDate())
                .build();
    }

    public CandidateProfileDto.CertificationItemDto toCertificationDto(CandidateCertification cert) {
        return CandidateProfileDto.CertificationItemDto.builder()
                .id(cert.getId())
                .name(cert.getName())
                .issuingOrganization(cert.getIssuingOrganization())
                .issueDate(cert.getIssueDate())
                .expiryDate(cert.getExpiryDate())
                .credentialId(cert.getCredentialId())
                .credentialUrl(cert.getCredentialUrl())
                .build();
    }
}
