package com.placement.tracker.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateInterviewExperienceRequest {

    @NotNull
    private Long companyId;

    @Size(max = 150)
    private String jobRole;

    @Min(2000) @Max(2100)
    private Integer experienceYear;

    @NotBlank @Size(max = 8000)
    private String content;

    @Size(max = 50)
    private String difficultyLevel;

    @Size(max = 50)
    private String outcome;
}
