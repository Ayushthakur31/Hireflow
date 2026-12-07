package com.hireflow.candidate.service;

import com.hireflow.candidate.dto.CandidateEducationRequest;
import com.hireflow.candidate.dto.CandidateExperienceRequest;
import com.hireflow.candidate.dto.CandidateProfileDto;
import com.hireflow.candidate.dto.CandidateSkillRequest;
import com.hireflow.candidate.dto.UpdateCandidateProfileRequest;
import com.hireflow.candidate.entity.Candidate;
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
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.SkillProficiency;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock private CandidateRepository candidateRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private CandidateSkillRepository candidateSkillRepository;
    @Mock private CandidateEducationRepository educationRepository;
    @Mock private CandidateExperienceRepository experienceRepository;
    @Mock private CandidateProjectRepository projectRepository;
    @Mock private CandidateCertificationRepository certificationRepository;

    private CandidateService candidateService;
    private Candidate candidate;

    @BeforeEach
    void setUp() {
        candidateService = new CandidateService(
                candidateRepository, skillRepository, candidateSkillRepository,
                educationRepository, experienceRepository, projectRepository,
                certificationRepository, new CandidateMapper());

        User user = User.builder()
                .id(101L)
                .email("cand@hireflow.dev")
                .fullName("Riya Verma")
                .passwordHash("hash")
                .role(Role.CANDIDATE)
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        candidate = Candidate.builder().id(11L).user(user).totalExperienceYears(2).build();

        UserPrincipal principal = new UserPrincipal(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updateMyProfile_updatesFieldsAndReturnsDto() {
        when(candidateRepository.findByUserId(101L)).thenReturn(Optional.of(candidate));
        when(candidateRepository.save(any())).thenReturn(candidate);
        when(candidateSkillRepository.findByCandidateIdOrderByIdAsc(11L)).thenReturn(List.of());
        when(educationRepository.findByCandidateIdOrderByStartYearDescIdDesc(11L)).thenReturn(List.of());
        when(experienceRepository.findByCandidateIdOrderByStartDateDescIdDesc(11L)).thenReturn(List.of());
        when(projectRepository.findByCandidateIdOrderByIdDesc(11L)).thenReturn(List.of());
        when(certificationRepository.findByCandidateIdOrderByIssueDateDescIdDesc(11L)).thenReturn(List.of());

        UpdateCandidateProfileRequest req = new UpdateCandidateProfileRequest();
        req.setFullName("Riya Verma");
        req.setLocation("Pune");
        req.setHeadline("Backend Java Engineer");
        req.setTotalExperienceYears(3);

        CandidateProfileDto dto = candidateService.updateMyProfile(req);

        assertThat(dto.getLocation()).isEqualTo("Pune");
        assertThat(dto.getHeadline()).isEqualTo("Backend Java Engineer");
        assertThat(dto.getTotalExperienceYears()).isEqualTo(3);
    }

    @Test
    void addOrUpdateSkill_normalizesNameAndReusesCatalogSkill() {
        when(candidateRepository.findByUserId(101L)).thenReturn(Optional.of(candidate));
        Skill existingSkill = Skill.builder().id(5L).name("Spring Boot").normalizedName("spring boot").build();
        when(skillRepository.findByNormalizedName("spring boot")).thenReturn(Optional.of(existingSkill));
        when(candidateSkillRepository.findByCandidateIdAndSkillNormalizedName(11L, "spring boot"))
                .thenReturn(Optional.empty());
        when(candidateSkillRepository.save(any(CandidateSkill.class))).thenAnswer(inv -> {
            CandidateSkill cs = inv.getArgument(0);
            cs.setId(99L);
            return cs;
        });

        CandidateSkillRequest req = new CandidateSkillRequest();
        req.setSkillName("  Spring Boot ");
        req.setProficiencyLevel(SkillProficiency.ADVANCED);
        req.setYearsOfExperience(3);

        CandidateProfileDto.SkillItemDto result = candidateService.addOrUpdateSkill(req);

        assertThat(result.getSkillName()).isEqualTo("Spring Boot");
        assertThat(result.getProficiencyLevel()).isEqualTo(SkillProficiency.ADVANCED);
        verify(skillRepository, never()).save(any());
    }

    @Test
    void addEducation_invalidYearRange_throwsBadRequest() {
        CandidateEducationRequest req = new CandidateEducationRequest();
        req.setInstitution("NIT");
        req.setDegree("B.Tech");
        req.setStartYear(2024);
        req.setEndYear(2020);

        assertThatThrownBy(() -> candidateService.addEducation(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("End year");
    }

    @Test
    void addExperience_endBeforeStart_throwsBadRequest() {
        CandidateExperienceRequest req = new CandidateExperienceRequest();
        req.setCompanyName("Acme");
        req.setJobTitle("SDE");
        req.setStartDate(LocalDate.of(2024, 5, 1));
        req.setEndDate(LocalDate.of(2023, 5, 1));
        req.setCurrent(false);

        assertThatThrownBy(() -> candidateService.addExperience(req))
                .isInstanceOf(BadRequestException.class);
    }
}
