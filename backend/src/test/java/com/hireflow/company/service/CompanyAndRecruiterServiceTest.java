package com.hireflow.company.service;

import com.hireflow.company.dto.CompanyDto;
import com.hireflow.company.dto.CompanyRequest;
import com.hireflow.company.entity.Company;
import com.hireflow.company.mapper.CompanyMapper;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.DuplicateResourceException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.recruiter.dto.AssociateCompanyRequest;
import com.hireflow.recruiter.dto.RecruiterProfileDto;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.mapper.RecruiterMapper;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.recruiter.service.RecruiterService;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompanyAndRecruiterServiceTest {

    @Mock private CompanyRepository companyRepository;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private UserRepository userRepository;

    private CompanyService companyService;
    private RecruiterService recruiterService;
    private Recruiter recruiter;

    @BeforeEach
    void setUp() {
        CompanyMapper companyMapper = new CompanyMapper();
        companyService = new CompanyService(companyRepository, recruiterRepository, companyMapper);
        recruiterService = new RecruiterService(
                recruiterRepository, companyRepository, userRepository, new RecruiterMapper(companyMapper));

        User recruiterUser = User.builder()
                .id(201L)
                .email("rec@acme.com")
                .fullName("Karan Mehta")
                .passwordHash("hash")
                .role(Role.RECRUITER)
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        recruiter = Recruiter.builder().id(21L).user(recruiterUser).jobTitle("Lead Recruiter").build();

        UserPrincipal principal = new UserPrincipal(recruiterUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createCompany_autoLinksUnlinkedRecruiter() {
        CompanyRequest req = new CompanyRequest();
        req.setName("CloudScale Corp");
        req.setIndustry("Cloud");
        req.setWebsite("https://cloudscale.example.com");

        when(companyRepository.existsByNameIgnoreCase("CloudScale Corp")).thenReturn(false);
        when(companyRepository.existsBySlug("cloudscale-corp")).thenReturn(false);
        when(companyRepository.save(any(Company.class))).thenAnswer(inv -> {
            Company c = inv.getArgument(0);
            c.setId(50L);
            return c;
        });
        when(recruiterRepository.findByUserId(201L)).thenReturn(Optional.of(recruiter));

        CompanyDto created = companyService.createCompany(req);

        assertThat(created.getId()).isEqualTo(50L);
        assertThat(created.getVerificationStatus()).isEqualTo(CompanyVerificationStatus.PENDING);
        assertThat(recruiter.getCompany()).isNotNull();
        assertThat(recruiter.isPrimaryContact()).isTrue();
        verify(recruiterRepository).save(recruiter);
    }

    @Test
    void createCompany_duplicateName_throwsConflict() {
        CompanyRequest req = new CompanyRequest();
        req.setName("Existing Inc");
        when(companyRepository.existsByNameIgnoreCase("Existing Inc")).thenReturn(true);

        assertThatThrownBy(() -> companyService.createCompany(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateAnotherCompany_throwsForbidden() {
        Company owned = Company.builder().id(1L).name("Own Co").slug("own-co").build();
        Company other = Company.builder().id(2L).name("Other Co").slug("other-co").build();
        recruiter.setCompany(owned);

        when(companyRepository.findById(2L)).thenReturn(Optional.of(other));
        when(recruiterRepository.findByUserId(201L)).thenReturn(Optional.of(recruiter));

        CompanyRequest req = new CompanyRequest();
        req.setName("Hijacked Name");

        assertThatThrownBy(() -> companyService.updateCompany(2L, req))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void associateWithCompany_setsCompanyAndPrimaryContactIfFirst() {
        Company target = Company.builder().id(77L).name("NovaTech").slug("novatech").build();
        when(recruiterRepository.findByUserId(201L)).thenReturn(Optional.of(recruiter));
        when(companyRepository.findById(77L)).thenReturn(Optional.of(target));
        when(recruiterRepository.countByCompanyId(77L)).thenReturn(0L);
        when(recruiterRepository.save(any(Recruiter.class))).thenReturn(recruiter);

        AssociateCompanyRequest req = new AssociateCompanyRequest();
        req.setCompanyId(77L);

        RecruiterProfileDto dto = recruiterService.associateWithCompany(req);

        assertThat(dto.getCompany().getId()).isEqualTo(77L);
        assertThat(dto.isPrimaryContact()).isTrue();
    }
}
