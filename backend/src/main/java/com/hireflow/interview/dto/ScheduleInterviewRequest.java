package com.hireflow.interview.dto;

import com.hireflow.entity.InterviewType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.Instant;

@Data
public class ScheduleInterviewRequest {

    @NotNull(message = "Application ID is required")
    private Long applicationId;

    @NotBlank(message = "Interview title is required")
    @Size(max = 180)
    private String title;

    @NotNull(message = "Interview type is required")
    private InterviewType interviewType;

    @NotNull(message = "Scheduled date/time is required")
    @Future(message = "Interview must be scheduled in the future")
    private Instant scheduledAt;

    @Min(15)
    @Max(480)
    private Integer durationMinutes = 60;

    @Size(max = 500)
    @Pattern(regexp = "^(https?://.+)?$", message = "Meeting link must start with http:// or https://")
    private String meetingLink;

    @Size(max = 250)
    private String locationDetails;

    @NotBlank(message = "Interviewer name is required")
    @Size(max = 150)
    private String interviewerName;

    @Email(message = "Please provide a valid interviewer email")
    @Size(max = 180)
    private String interviewerEmail;

    @Size(max = 2000)
    private String notes;
}
