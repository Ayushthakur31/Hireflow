package com.hireflow.company.service;

import com.hireflow.company.dto.CompanyDto;
import com.hireflow.company.dto.CompanyRequest;
import com.hireflow.company.dto.CompanyVerificationDto;
import com.hireflow.company.dto.UpdateCompanyLogoRequest;
import com.hireflow.company.entity.Company;
import com.hireflow.company.mapper.CompanyMapper;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.dto.PagedResponse;
import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.entity.Role;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.DuplicateResourceException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final RecruiterRepository recruiterRepository;
    private final CompanyMapper companyMapper;

    @Transactional
    public CompanyDto createCompany(CompanyRequest request) {
        String name = request.getName().trim();
        if (companyRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A company with this name already exists");
        }

        Company company = Company.builder()
                .name(name)
                .slug(toUniqueSlug(name))
                .industry(trimToNull(request.getIndustry()))
                .companySize(trimToNull(request.getCompanySize()))
                .website(trimToNull(request.getWebsite()))
                .headquarters(trimToNull(request.getHeadquarters()))
                .description(trimToNull(request.getDescription()))
                .logoUrl(trimToNull(request.getLogoUrl()))
                .verificationStatus(CompanyVerificationStatus.PENDING)
                .build();
        company = companyRepository.save(company);

        // Auto-associate if the creator is a recruiter without a company yet
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.RECRUITER) {
            Recruiter recruiter = recruiterRepository.findByUserId(currentUser.getId()).orElse(null);
            if (recruiter != null && recruiter.getCompany() == null) {
                recruiter.setCompany(company);
                recruiter.setPrimaryContact(true);
                recruiterRepository.save(recruiter);
            }
        }

        return companyMapper.toDto(company);
    }

    @Transactional(readOnly = true)
    public CompanyDto getCompanyById(Long id) {
        return companyMapper.toDto(findCompanyOrThrow(id));
    }

    @Transactional(readOnly = true)
    public CompanyDto getMyCompany() {
        Long userId = SecurityUtils.getCurrentUserId();
        Recruiter recruiter = recruiterRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        if (recruiter.getCompany() == null) {
            throw new ResourceNotFoundException("No company is associated with your recruiter profile yet");
        }
        return companyMapper.toDto(recruiter.getCompany());
    }

    @Transactional(readOnly = true)
    public PagedResponse<CompanyDto> listCompanies(String keyword, boolean verifiedOnly, Pageable pageable) {
        String trimmedKeyword = trimToNull(keyword);
        Page<Company> page;
        if (verifiedOnly && trimmedKeyword != null) {
            page = companyRepository.findByVerificationStatusAndNameContainingIgnoreCase(
                    CompanyVerificationStatus.VERIFIED, trimmedKeyword, pageable);
        } else if (verifiedOnly) {
            page = companyRepository.findByVerificationStatus(CompanyVerificationStatus.VERIFIED, pageable);
        } else if (trimmedKeyword != null) {
            page = companyRepository.findByNameContainingIgnoreCase(trimmedKeyword, pageable);
        } else {
            page = companyRepository.findAll(pageable);
        }
        return PagedResponse.from(page.map(companyMapper::toDto));
    }

    @Transactional
    public CompanyDto updateCompany(Long id, CompanyRequest request) {
        Company company = findCompanyOrThrow(id);
        assertCompanyManagementAccess(id);

        String updatedName = request.getName().trim();
        companyRepository.findByNameIgnoreCase(updatedName).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Another company already uses the name: " + updatedName);
            }
        });

        company.setName(updatedName);
        company.setIndustry(trimToNull(request.getIndustry()));
        company.setCompanySize(trimToNull(request.getCompanySize()));
        company.setWebsite(trimToNull(request.getWebsite()));
        company.setHeadquarters(trimToNull(request.getHeadquarters()));
        company.setDescription(trimToNull(request.getDescription()));
        if (request.getLogoUrl() != null) {
            company.setLogoUrl(trimToNull(request.getLogoUrl()));
        }

        return companyMapper.toDto(companyRepository.save(company));
    }

    @Transactional
    public CompanyDto updateCompanyLogo(Long id, UpdateCompanyLogoRequest request) {
        Company company = findCompanyOrThrow(id);
        assertCompanyManagementAccess(id);
        company.setLogoUrl(request.getLogoUrl().trim());
        return companyMapper.toDto(companyRepository.save(company));
    }

    @Transactional
    public CompanyVerificationDto submitVerificationRequest(Long id) {
        Company company = findCompanyOrThrow(id);
        assertCompanyManagementAccess(id);

        if (company.getVerificationStatus() == CompanyVerificationStatus.VERIFIED) {
            throw new BadRequestException("Company is already verified");
        }
        if (company.getWebsite() == null && company.getIndustry() == null) {
            throw new BadRequestException("Please provide company website or industry before requesting verification");
        }

        company.setVerificationStatus(CompanyVerificationStatus.PENDING);
        company.setVerifiedAt(null);
        company.setVerifiedByUserId(null);
        company = companyRepository.save(company);

        return toVerificationDto(company);
    }

    @Transactional(readOnly = true)
    public CompanyVerificationDto getVerificationStatus(Long id) {
        Company company = findCompanyOrThrow(id);
        assertCompanyManagementAccess(id);
        return toVerificationDto(company);
    }

    public void assertCompanyManagementAccess(Long companyId) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }
        if (currentUser.getRole() != Role.RECRUITER) {
            throw new ForbiddenException("Only authorized recruiters or admins can manage company resources");
        }
        Recruiter recruiter = recruiterRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
        if (recruiter.getCompany() == null || !recruiter.getCompany().getId().equals(companyId)) {
            throw new ForbiddenException("You are not authorized to access or modify this company");
        }
    }

    private Company findCompanyOrThrow(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + id));
    }

    private CompanyVerificationDto toVerificationDto(Company company) {
        return CompanyVerificationDto.builder()
                .companyId(company.getId())
                .companyName(company.getName())
                .verificationStatus(company.getVerificationStatus())
                .verifiedAt(company.getVerifiedAt())
                .build();
    }

    private String toUniqueSlug(String name) {
        String base = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isEmpty()) {
            base = "company";
        }
        String candidate = base;
        int suffix = 1;
        while (companyRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
