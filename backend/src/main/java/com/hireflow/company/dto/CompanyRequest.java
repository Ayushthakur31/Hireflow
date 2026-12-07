package com.hireflow.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CompanyRequest {

    @NotBlank(message = "Company name is required")
    @Size(max = 180)
    private String name;

    @Size(max = 120)
    private String industry;

    @Size(max = 60)
    private String companySize;

    @Size(max = 255)
    private String website;

    @Size(max = 180)
    private String headquarters;

    @Size(max = 4000)
    private String description;

    @Size(max = 500)
    private String logoUrl;
}
