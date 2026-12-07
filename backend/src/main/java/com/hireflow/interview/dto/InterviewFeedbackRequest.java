package com.hireflow.interview.dto;

import com.hireflow.entity.Recommendation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class InterviewFeedbackRequest {

    @NotNull(message = "Technical score is required")
    @Min(1)
    @Max(5)
    private Integer technicalScore;

    @NotNull(message = "Communication score is required")
    @Min(1)
    @Max(5)
    private Integer communicationScore;

    @NotNull(message = "Problem solving score is required")
    @Min(1)
    @Max(5)
    private Integer problemSolvingScore;

    @NotNull(message = "Overall rating is required")
    @Min(1)
    @Max(5)
    private Integer overallRating;

    @NotNull(message = "Recommendation is required")
    private Recommendation recommendation;

    @Size(max = 4000)
    private String comments;
}
