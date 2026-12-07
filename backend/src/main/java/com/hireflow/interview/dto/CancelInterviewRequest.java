package com.hireflow.interview.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CancelInterviewRequest {

    @Size(max = 1000, message = "Cancellation reason must not exceed 1000 characters")
    private String reason;
}
