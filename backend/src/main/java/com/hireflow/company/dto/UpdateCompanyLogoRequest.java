package com.hireflow.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateCompanyLogoRequest {

    @NotBlank(message = "Logo URL is required")
    @Size(max = 500, message = "Logo URL must not exceed 500 characters")
    private String logoUrl;
}
