package com.hireflow.candidate.service;

import com.hireflow.candidate.dto.CandidateCertificationRequest;
import com.hireflow.candidate.dto.CandidateEducationRequest;
import com.hireflow.candidate.dto.CandidateExperienceRequest;
import com.hireflow.candidate.dto.CandidateProfileDto;
import com.hireflow.candidate.dto.CandidateProjectRequest;
import com.hireflow.candidate.dto.CandidateSkillRequest;
import com.hireflow.candidate.dto.UpdateCandidateProfileRequest;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.entity.CandidateCertification;
import com.hireflow.candidate.entity.CandidateEducation;
import com.hireflow.candidate.entity.CandidateExperience;
import com.hireflow.candidate.entity.CandidateProject;
import com.hireflow.candidate.entity.CandidateSkill;
import com.hireflow.candidate.entity.Skill;
import com.hireflow.candidate.mapper.CandidateMapper;
import com.hireflow.candidate.repository.CandidateCertificationRepository;
import com.hireflow.candidate.repository.CandidateEducationRepository;
import com.hireflow.candidate.repository.CandidateExperienceRepository;
import com.hireflow.candidate.repository.CandidateProjectRepository;
import com.hireflow.candidate.repository.CandidateRepository;
import com.hireflow.candidate.repository.CandidateSkillRepository;
import com.hireflow.candidate.repository.SkillRepository;
import com.hireflow.entity.SkillProficiency;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final SkillRepository skillRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final CandidateEducationRepository educationRepository;
    private final CandidateExperienceRepository experienceRepository;
    private final CandidateProjectRepository projectRepository;
    private final CandidateCertificationRepository certificationRepository;
    private final CandidateMapper candidateMapper;

    @Transactional(readOnly = true)
    public CandidateProfileDto getMyProfile() {
        Candidate candidate = getCurrentCandidate();
        return assembleProfile(candidate);
    }

    @Transactional(readOnly = true)
    public CandidateProfileDto getProfileById(Long candidateId) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + candidateId));
        return assembleProfile(candidate);
    }

    @Transactional
    public CandidateProfileDto updateMyProfile(UpdateCandidateProfileRequest request) {
        Candidate candidate = getCurrentCandidate();
        candidate.getUser().setFullName(request.getFullName().trim());
        candidate.setPhone(trimToNull(request.getPhone()));
        candidate.setLocation(trimToNull(request.getLocation()));
        candidate.setHeadline(trimToNull(request.getHeadline()));
        candidate.setSummary(trimToNull(request.getSummary()));
        if (request.getTotalExperienceYears() != null) {
            candidate.setTotalExperienceYears(request.getTotalExperienceYears());
        }
        candidate.setLinkedinUrl(trimToNull(request.getLinkedinUrl()));
        candidate.setGithubUrl(trimToNull(request.getGithubUrl()));
        candidate.setPortfolioUrl(trimToNull(request.getPortfolioUrl()));

        candidateRepository.save(candidate);
        return assembleProfile(candidate);
    }

    // --- Skills ---

    @Transactional
    public CandidateProfileDto.SkillItemDto addOrUpdateSkill(CandidateSkillRequest request) {
        Candidate candidate = getCurrentCandidate();
        CandidateSkill saved = upsertSkill(candidate, request);
        return candidateMapper.toSkillDto(saved);
    }

    @Transactional
    public List<CandidateProfileDto.SkillItemDto> replaceSkills(List<CandidateSkillRequest> requests) {
        Candidate candidate = getCurrentCandidate();
        candidateSkillRepository.deleteByCandidateId(candidate.getId());
        candidateSkillRepository.flush();

        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        // Deduplicate by normalized skill name preserving insertion order
        Map<String, CandidateSkillRequest> unique = new LinkedHashMap<>();
        for (CandidateSkillRequest req : requests) {
            String normalized = normalizeSkill(req.getSkillName());
            if (!normalized.isEmpty()) {
                unique.put(normalized, req);
            }
        }

        List<CandidateProfileDto.SkillItemDto> result = new ArrayList<>();
        for (CandidateSkillRequest req : unique.values()) {
            result.add(candidateMapper.toSkillDto(upsertSkill(candidate, req)));
        }
        return result;
    }

    @Transactional
    public void removeSkill(Long candidateSkillId) {
        Candidate candidate = getCurrentCandidate();
        CandidateSkill skill = candidateSkillRepository.findByIdAndCandidateId(candidateSkillId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found on your profile"));
        candidateSkillRepository.delete(skill);
    }

    // --- Education ---

    @Transactional
    public CandidateProfileDto.EducationItemDto addEducation(CandidateEducationRequest request) {
        validateYearRange(request.getStartYear(), request.getEndYear());
        Candidate candidate = getCurrentCandidate();
        CandidateEducation edu = CandidateEducation.builder()
                .candidate(candidate)
                .institution(request.getInstitution().trim())
                .degree(request.getDegree().trim())
                .fieldOfStudy(trimToNull(request.getFieldOfStudy()))
                .startYear(request.getStartYear())
                .endYear(request.getEndYear())
                .grade(trimToNull(request.getGrade()))
                .description(trimToNull(request.getDescription()))
                .build();
        return candidateMapper.toEducationDto(educationRepository.save(edu));
    }

    @Transactional
    public CandidateProfileDto.EducationItemDto updateEducation(Long eduId, CandidateEducationRequest request) {
        validateYearRange(request.getStartYear(), request.getEndYear());
        Candidate candidate = getCurrentCandidate();
        CandidateEducation edu = educationRepository.findByIdAndCandidateId(eduId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found with id: " + eduId));
        edu.setInstitution(request.getInstitution().trim());
        edu.setDegree(request.getDegree().trim());
        edu.setFieldOfStudy(trimToNull(request.getFieldOfStudy()));
        edu.setStartYear(request.getStartYear());
        edu.setEndYear(request.getEndYear());
        edu.setGrade(trimToNull(request.getGrade()));
        edu.setDescription(trimToNull(request.getDescription()));
        return candidateMapper.toEducationDto(educationRepository.save(edu));
    }

    @Transactional
    public void deleteEducation(Long eduId) {
        Candidate candidate = getCurrentCandidate();
        CandidateEducation edu = educationRepository.findByIdAndCandidateId(eduId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found with id: " + eduId));
        educationRepository.delete(edu);
    }

    // --- Experience ---

    @Transactional
    public CandidateProfileDto.ExperienceItemDto addExperience(CandidateExperienceRequest request) {
        LocalDate effectiveEnd = resolveEffectiveEndDate(request.isCurrent(), request.getStartDate(), request.getEndDate());
        Candidate candidate = getCurrentCandidate();
        CandidateExperience exp = CandidateExperience.builder()
                .candidate(candidate)
                .companyName(request.getCompanyName().trim())
                .jobTitle(request.getJobTitle().trim())
                .location(trimToNull(request.getLocation()))
                .startDate(request.getStartDate())
                .endDate(effectiveEnd)
                .isCurrent(request.isCurrent())
                .description(trimToNull(request.getDescription()))
                .build();
        return candidateMapper.toExperienceDto(experienceRepository.save(exp));
    }

    @Transactional
    public CandidateProfileDto.ExperienceItemDto updateExperience(Long expId, CandidateExperienceRequest request) {
        LocalDate effectiveEnd = resolveEffectiveEndDate(request.isCurrent(), request.getStartDate(), request.getEndDate());
        Candidate candidate = getCurrentCandidate();
        CandidateExperience exp = experienceRepository.findByIdAndCandidateId(expId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found with id: " + expId));
        exp.setCompanyName(request.getCompanyName().trim());
        exp.setJobTitle(request.getJobTitle().trim());
        exp.setLocation(trimToNull(request.getLocation()));
        exp.setStartDate(request.getStartDate());
        exp.setEndDate(effectiveEnd);
        exp.setCurrent(request.isCurrent());
        exp.setDescription(trimToNull(request.getDescription()));
        return candidateMapper.toExperienceDto(experienceRepository.save(exp));
    }

    @Transactional
    public void deleteExperience(Long expId) {
        Candidate candidate = getCurrentCandidate();
        CandidateExperience exp = experienceRepository.findByIdAndCandidateId(expId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found with id: " + expId));
        experienceRepository.delete(exp);
    }

    // --- Projects ---

    @Transactional
    public CandidateProfileDto.ProjectItemDto addProject(CandidateProjectRequest request) {
        validateDateRange(request.getStartDate(), request.getEndDate(), "Project end date cannot precede start date");
        Candidate candidate = getCurrentCandidate();
        CandidateProject project = CandidateProject.builder()
                .candidate(candidate)
                .title(request.getTitle().trim())
                .techStack(trimToNull(request.getTechStack()))
                .description(trimToNull(request.getDescription()))
                .projectUrl(trimToNull(request.getProjectUrl()))
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        return candidateMapper.toProjectDto(projectRepository.save(project));
    }

    @Transactional
    public CandidateProfileDto.ProjectItemDto updateProject(Long projectId, CandidateProjectRequest request) {
        validateDateRange(request.getStartDate(), request.getEndDate(), "Project end date cannot precede start date");
        Candidate candidate = getCurrentCandidate();
        CandidateProject project = projectRepository.findByIdAndCandidateId(projectId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project entry not found with id: " + projectId));
        project.setTitle(request.getTitle().trim());
        project.setTechStack(trimToNull(request.getTechStack()));
        project.setDescription(trimToNull(request.getDescription()));
        project.setProjectUrl(trimToNull(request.getProjectUrl()));
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        return candidateMapper.toProjectDto(projectRepository.save(project));
    }

    @Transactional
    public void deleteProject(Long projectId) {
        Candidate candidate = getCurrentCandidate();
        CandidateProject project = projectRepository.findByIdAndCandidateId(projectId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project entry not found with id: " + projectId));
        projectRepository.delete(project);
    }

    // --- Certifications ---

    @Transactional
    public CandidateProfileDto.CertificationItemDto addCertification(CandidateCertificationRequest request) {
        validateDateRange(request.getIssueDate(), request.getExpiryDate(), "Certification expiry date cannot precede issue date");
        Candidate candidate = getCurrentCandidate();
        CandidateCertification cert = CandidateCertification.builder()
                .candidate(candidate)
                .name(request.getName().trim())
                .issuingOrganization(request.getIssuingOrganization().trim())
                .issueDate(request.getIssueDate())
                .expiryDate(request.getExpiryDate())
                .credentialId(trimToNull(request.getCredentialId()))
                .credentialUrl(trimToNull(request.getCredentialUrl()))
                .build();
        return candidateMapper.toCertificationDto(certificationRepository.save(cert));
    }

    @Transactional
    public CandidateProfileDto.CertificationItemDto updateCertification(Long certId, CandidateCertificationRequest request) {
        validateDateRange(request.getIssueDate(), request.getExpiryDate(), "Certification expiry date cannot precede issue date");
        Candidate candidate = getCurrentCandidate();
        CandidateCertification cert = certificationRepository.findByIdAndCandidateId(certId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Certification entry not found with id: " + certId));
        cert.setName(request.getName().trim());
        cert.setIssuingOrganization(request.getIssuingOrganization().trim());
        cert.setIssueDate(request.getIssueDate());
        cert.setExpiryDate(request.getExpiryDate());
        cert.setCredentialId(trimToNull(request.getCredentialId()));
        cert.setCredentialUrl(trimToNull(request.getCredentialUrl()));
        return candidateMapper.toCertificationDto(certificationRepository.save(cert));
    }

    @Transactional
    public void deleteCertification(Long certId) {
        Candidate candidate = getCurrentCandidate();
        CandidateCertification cert = certificationRepository.findByIdAndCandidateId(certId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Certification entry not found with id: " + certId));
        certificationRepository.delete(cert);
    }

    // --- Helpers ---

    public Candidate getCurrentCandidate() {
        Long userId = SecurityUtils.getCurrentUserId();
        return candidateRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found for current user"));
    }

    private CandidateProfileDto assembleProfile(Candidate candidate) {
        Long cid = candidate.getId();
        return candidateMapper.toDto(
                candidate,
                candidateSkillRepository.findByCandidateIdOrderByIdAsc(cid),
                educationRepository.findByCandidateIdOrderByStartYearDescIdDesc(cid),
                experienceRepository.findByCandidateIdOrderByStartDateDescIdDesc(cid),
                projectRepository.findByCandidateIdOrderByIdDesc(cid),
                certificationRepository.findByCandidateIdOrderByIssueDateDescIdDesc(cid)
        );
    }

    private CandidateSkill upsertSkill(Candidate candidate, CandidateSkillRequest request) {
        String display = request.getSkillName().trim();
        String normalized = normalizeSkill(display);
        if (normalized.isEmpty()) {
            throw new BadRequestException("Skill name cannot be blank");
        }

        Skill skill = skillRepository.findByNormalizedName(normalized)
                .orElseGet(() -> skillRepository.save(Skill.builder()
                        .name(display)
                        .normalizedName(normalized)
                        .build()));

        CandidateSkill candidateSkill = candidateSkillRepository
                .findByCandidateIdAndSkillNormalizedName(candidate.getId(), normalized)
                .orElseGet(() -> CandidateSkill.builder()
                        .candidate(candidate)
                        .skill(skill)
                        .build());

        candidateSkill.setProficiencyLevel(
                request.getProficiencyLevel() != null ? request.getProficiencyLevel() : SkillProficiency.INTERMEDIATE);
        candidateSkill.setYearsOfExperience(request.getYearsOfExperience());
        return candidateSkillRepository.save(candidateSkill);
    }

    private String normalizeSkill(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void validateYearRange(Integer startYear, Integer endYear) {
        if (startYear != null && endYear != null && endYear < startYear) {
            throw new BadRequestException("End year cannot be earlier than start year");
        }
    }

    private LocalDate resolveEffectiveEndDate(boolean isCurrent, LocalDate startDate, LocalDate endDate) {
        if (isCurrent) {
            return null;
        }
        validateDateRange(startDate, endDate, "Experience end date cannot precede start date");
        return endDate;
    }

    private void validateDateRange(LocalDate start, LocalDate end, String message) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BadRequestException(message);
        }
    }
}
