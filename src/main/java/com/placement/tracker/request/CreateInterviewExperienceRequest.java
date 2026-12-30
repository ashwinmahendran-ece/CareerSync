package com.placement.tracker.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateInterviewExperienceRequest {

    @NotNull
    private Long companyId;

    private String jobRole;
    private Integer experienceYear;

    @NotBlank
    private String content;

    private String difficultyLevel;
    private String outcome;
}
