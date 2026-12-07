package com.hireflow.recruiter.service;

import com.hireflow.company.entity.Company;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.DuplicateResourceException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.recruiter.dto.AssociateCompanyRequest;
import com.hireflow.recruiter.dto.RecruiterProfileDto;
import com.hireflow.recruiter.dto.RecruiterProfileRequest;
import com.hireflow.recruiter.dto.UpdateDesignationRequest;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.mapper.RecruiterMapper;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecruiterService {

    private final RecruiterRepository recruiterRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final RecruiterMapper recruiterMapper;

    @Transactional
    public RecruiterProfileDto createProfile(RecruiterProfileRequest request) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() != Role.RECRUITER) {
            throw new ForbiddenException("Only users with RECRUITER role can create a recruiter profile");
        }
        if (recruiterRepository.findByUserId(currentUser.getId()).isPresent()) {
            throw new DuplicateResourceException("Recruiter profile already exists for this user");
        }

        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setFullName(request.getFullName().trim());

        Company company = null;
        boolean primary = false;
        if (request.getCompanyId() != null) {
            company = companyRepository.findById(request.getCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + request.getCompanyId()));
            primary = recruiterRepository.countByCompanyId(company.getId()) == 0;
        }

        Recruiter recruiter = Recruiter.builder()
                .user(user)
                .company(company)
                .jobTitle(trimToNull(request.getJobTitle()))
                .phone(trimToNull(request.getPhone()))
                .department(trimToNull(request.getDepartment()))
                .isPrimaryContact(primary)
                .build();

        return recruiterMapper.toDto(recruiterRepository.save(recruiter));
    }

    @Transactional(readOnly = true)
    public RecruiterProfileDto getMyProfile() {
        return recruiterMapper.toDto(getCurrentRecruiter());
    }

    @Transactional(readOnly = true)
    public RecruiterProfileDto getRecruiterById(Long recruiterId) {
        Recruiter target = recruiterRepository.findById(recruiterId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter not found with id: " + recruiterId));

        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.ADMIN) {
            return recruiterMapper.toDto(target);
        }

        Recruiter caller = getCurrentRecruiter();
        boolean sameUser = caller.getId().equals(target.getId());
        boolean sameCompany = caller.getCompany() != null
                && target.getCompany() != null
                && caller.getCompany().getId().equals(target.getCompany().getId());

        if (!sameUser && !sameCompany) {
            throw new ForbiddenException("You are not authorized to view recruiters outside your company");
        }
        return recruiterMapper.toDto(target);
    }

    @Transactional
    public RecruiterProfileDto updateMyProfile(RecruiterProfileRequest request) {
        Recruiter recruiter = getCurrentRecruiter();
        recruiter.getUser().setFullName(request.getFullName().trim());
        recruiter.setJobTitle(trimToNull(request.getJobTitle()));
        recruiter.setPhone(trimToNull(request.getPhone()));
        recruiter.setDepartment(trimToNull(request.getDepartment()));

        if (request.getCompanyId() != null) {
            Company company = companyRepository.findById(request.getCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + request.getCompanyId()));
            attachCompany(recruiter, company);
        }

        return recruiterMapper.toDto(recruiterRepository.save(recruiter));
    }

    @Transactional
    public RecruiterProfileDto updateDesignation(UpdateDesignationRequest request) {
        Recruiter recruiter = getCurrentRecruiter();
        if (request.getJobTitle() != null) {
            recruiter.setJobTitle(trimToNull(request.getJobTitle()));
        }
        if (request.getDepartment() != null) {
            recruiter.setDepartment(trimToNull(request.getDepartment()));
        }
        return recruiterMapper.toDto(recruiterRepository.save(recruiter));
    }

    @Transactional
    public RecruiterProfileDto associateWithCompany(AssociateCompanyRequest request) {
        Recruiter recruiter = getCurrentRecruiter();
        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + request.getCompanyId()));
        attachCompany(recruiter, company);
        return recruiterMapper.toDto(recruiterRepository.save(recruiter));
    }

    @Transactional(readOnly = true)
    public List<RecruiterProfileDto> getMyCompanyRecruiters() {
        Recruiter recruiter = getCurrentRecruiter();
        if (recruiter.getCompany() == null) {
            throw new BadRequestException("Recruiter is not associated with any company");
        }
        return recruiterRepository.findByCompanyIdOrderByIsPrimaryContactDescIdAsc(recruiter.getCompany().getId())
                .stream()
                .map(recruiterMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RecruiterProfileDto> getRecruitersByCompany(Long companyId) {
        if (!companyRepository.existsById(companyId)) {
            throw new ResourceNotFoundException("Company not found with id: " + companyId);
        }

        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() != Role.ADMIN) {
            Recruiter caller = getCurrentRecruiter();
            if (caller.getCompany() == null || !caller.getCompany().getId().equals(companyId)) {
                throw new ForbiddenException("You are not authorized to view recruiters of another company");
            }
        }

        return recruiterRepository.findByCompanyIdOrderByIsPrimaryContactDescIdAsc(companyId)
                .stream()
                .map(recruiterMapper::toDto)
                .toList();
    }

    public Recruiter getCurrentRecruiter() {
        Long userId = SecurityUtils.getCurrentUserId();
        return recruiterRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found for current user"));
    }

    public Recruiter getCurrentRecruiterWithCompany() {
        Recruiter recruiter = getCurrentRecruiter();
        if (recruiter.getCompany() == null) {
            throw new BadRequestException("You must associate your recruiter profile with a company first");
        }
        return recruiter;
    }

    private void attachCompany(Recruiter recruiter, Company company) {
        boolean alreadyInCompany = recruiter.getCompany() != null && recruiter.getCompany().getId().equals(company.getId());
        if (!alreadyInCompany) {
            long existingCount = recruiterRepository.countByCompanyId(company.getId());
            recruiter.setCompany(company);
            recruiter.setPrimaryContact(existingCount == 0);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
