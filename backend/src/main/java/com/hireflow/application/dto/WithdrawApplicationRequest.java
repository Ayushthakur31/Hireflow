package com.hireflow.application.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class WithdrawApplicationRequest {

    @Size(max = 1000, message = "Withdrawal reason must not exceed 1000 characters")
    private String remarks;
}
