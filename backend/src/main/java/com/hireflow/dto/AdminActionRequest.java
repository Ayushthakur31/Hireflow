package com.hireflow.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminActionRequest {

    @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
    private String remarks;
}
