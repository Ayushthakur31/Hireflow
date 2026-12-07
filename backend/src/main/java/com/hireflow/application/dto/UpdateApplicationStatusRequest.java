package com.hireflow.application.dto;

import com.hireflow.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateApplicationStatusRequest {

    @NotNull(message = "Target application status is required")
    private ApplicationStatus status;

    @Size(max = 2000)
    private String remarks;

    @Size(max = 4000)
    private String internalNotes;
}
