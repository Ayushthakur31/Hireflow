package com.hireflow.recruiter.mapper;

import com.hireflow.company.mapper.CompanyMapper;
import com.hireflow.recruiter.dto.RecruiterProfileDto;
import com.hireflow.recruiter.entity.Recruiter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecruiterMapper {

    private final CompanyMapper companyMapper;

    public RecruiterProfileDto toDto(Recruiter recruiter) {
        if (recruiter == null) {
            return null;
        }
        return RecruiterProfileDto.builder()
                .id(recruiter.getId())
                .userId(recruiter.getUser().getId())
                .fullName(recruiter.getUser().getFullName())
                .email(recruiter.getUser().getEmail())
                .jobTitle(recruiter.getJobTitle())
                .phone(recruiter.getPhone())
                .department(recruiter.getDepartment())
                .isPrimaryContact(recruiter.isPrimaryContact())
                .company(companyMapper.toDto(recruiter.getCompany()))
                .createdAt(recruiter.getCreatedAt())
                .updatedAt(recruiter.getUpdatedAt())
                .build();
    }
}
