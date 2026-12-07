package com.hireflow.company.mapper;

import com.hireflow.company.dto.CompanyDto;
import com.hireflow.company.entity.Company;
import org.springframework.stereotype.Component;

@Component
public class CompanyMapper {

    public CompanyDto toDto(Company company) {
        if (company == null) {
            return null;
        }
        return CompanyDto.builder()
                .id(company.getId())
                .name(company.getName())
                .slug(company.getSlug())
                .industry(company.getIndustry())
                .companySize(company.getCompanySize())
                .website(company.getWebsite())
                .headquarters(company.getHeadquarters())
                .description(company.getDescription())
                .logoUrl(company.getLogoUrl())
                .verificationStatus(company.getVerificationStatus())
                .verifiedAt(company.getVerifiedAt())
                .createdAt(company.getCreatedAt())
                .build();
    }
}
