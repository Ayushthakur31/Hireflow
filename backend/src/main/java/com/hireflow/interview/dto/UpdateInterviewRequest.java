package com.hireflow.interview.dto;

import com.hireflow.entity.InterviewStatus;
import com.hireflow.entity.InterviewType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.Instant;

@Data
public class UpdateInterviewRequest {

    @Size(max = 180)
    private String title;

    private InterviewType interviewType;

    private Instant scheduledAt;

    @Min(15)
    @Max(480)
    private Integer durationMinutes;

    @Size(max = 500)
    @Pattern(regexp = "^(https?://.+)?$", message = "Meeting link must start with http:// or https://")
    private String meetingLink;

    @Size(max = 250)
    private String locationDetails;

    @Size(max = 150)
    private String interviewerName;

    @Email(message = "Please provide a valid interviewer email")
    @Size(max = 180)
    private String interviewerEmail;

    private InterviewStatus status;

    @Size(max = 2000)
    private String notes;
}
