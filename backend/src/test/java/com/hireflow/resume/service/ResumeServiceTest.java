package com.hireflow.resume.service;

import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.repository.CandidateRepository;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.entity.Company;
import com.hireflow.config.StorageProperties;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.resume.dto.ResumeDto;
import com.hireflow.resume.entity.Resume;
import com.hireflow.resume.mapper.ResumeMapper;
import com.hireflow.resume.repository.ResumeRepository;
import com.hireflow.resume.storage.StorageService;
import com.hireflow.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeServiceTest {

    @Mock private ResumeRepository resumeRepository;
    @Mock private CandidateRepository candidateRepository;
    @Mock private CandidateService candidateService;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private ApplicationRepository applicationRepository;
    @Mock private StorageService storageService;

    private ResumeService resumeService;
    private Candidate candidate;
    private User candidateUser;

    @BeforeEach
    void setUp() {
        StorageProperties props = new StorageProperties();
        props.setMaxFileSizeBytes(5_242_880L);
        resumeService = new ResumeService(
                resumeRepository, candidateRepository, candidateService,
                recruiterRepository, applicationRepository, storageService,
                props, new ResumeMapper());

        candidateUser = User.builder()
                .id(15L).email("cand@test.com").fullName("Cand")
                .passwordHash("h").role(Role.CANDIDATE).accountStatus(AccountStatus.ACTIVE).build();
        candidate = Candidate.builder().id(105L).user(candidateUser).build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uploadValidPdf_storesAndSetsPrimary() {
        byte[] pdfBytes = "%PDF-1.4\nSample Resume".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", pdfBytes);

        when(candidateService.getCurrentCandidate()).thenReturn(candidate);
        when(storageService.store(file, "candidate-105", ".pdf"))
                .thenReturn(new StorageService.StoredFile("candidate-105/uuid.pdf", "uuid.pdf", pdfBytes.length, "abc"));
        when(resumeRepository.findByCandidateIdOrderByCreatedAtDescIdDesc(105L)).thenReturn(List.of());
        when(resumeRepository.save(any(Resume.class))).thenAnswer(inv -> {
            Resume r = inv.getArgument(0);
            r.setId(77L);
            return r;
        });

        ResumeDto dto = resumeService.uploadResume(file, true);

        assertThat(dto.getId()).isEqualTo(77L);
        assertThat(dto.isActive()).isTrue();
        assertThat(candidate.getActiveResumeId()).isEqualTo(77L);
    }

    @Test
    void uploadSpoofedPdfSignature_throwsBadRequest() {
        byte[] fakeBytes = "NOT-A-PDF".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "fake.pdf", "application/pdf", fakeBytes);

        assertThatThrownBy(() -> resumeService.uploadResume(file, true))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PDF file signature");
    }

    @Test
    void uploadExecutableExtension_throwsBadRequest() {
        MockMultipartFile file = new MockMultipartFile("file", "malware.exe", "application/octet-stream", new byte[]{1, 2, 3});

        assertThatThrownBy(() -> resumeService.uploadResume(file, true))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PDF and DOCX");
    }

    @Test
    void downloadResume_recruiterOfNonApplicantCompany_throwsForbidden() {
        Resume resume = Resume.builder().id(88L).candidate(candidate).storageKey("k").contentType("application/pdf").build();
        User otherRecUser = User.builder()
                .id(44L).email("other@co.com").fullName("Other").passwordHash("h")
                .role(Role.RECRUITER).accountStatus(AccountStatus.ACTIVE).build();
        Company otherCo = Company.builder().id(99L).name("OtherCo").slug("otherco").build();
        Recruiter otherRec = Recruiter.builder().id(55L).user(otherRecUser).company(otherCo).build();

        UserPrincipal principal = new UserPrincipal(otherRecUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        when(resumeRepository.findById(88L)).thenReturn(Optional.of(resume));
        when(recruiterRepository.findByUserId(44L)).thenReturn(Optional.of(otherRec));
        when(applicationRepository.existsByCandidateIdAndJobCompanyId(105L, 99L)).thenReturn(false);

        assertThatThrownBy(() -> resumeService.downloadResume(88L))
                .isInstanceOf(ForbiddenException.class);
    }
}
