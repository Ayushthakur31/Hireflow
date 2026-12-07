package com.hireflow.candidate.dto;

import com.hireflow.entity.SkillProficiency;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CandidateSkillRequest {

    @NotBlank(message = "Skill name is required")
    @Size(max = 100)
    private String skillName;

    private SkillProficiency proficiencyLevel = SkillProficiency.INTERMEDIATE;

    @Min(0)
    @Max(50)
    private Integer yearsOfExperience;
}
