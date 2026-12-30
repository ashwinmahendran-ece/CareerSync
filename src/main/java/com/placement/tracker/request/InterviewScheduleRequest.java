package com.placement.tracker.request;

import com.placement.tracker.enums.InterviewRoundType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InterviewScheduleRequest {
    @NotNull
    private Long applicationId;

    @NotNull @Min(1)
    private Integer roundNumber;

    @NotBlank
    private String roundName;

    @NotNull
    private InterviewRoundType roundType;

    @NotNull
    private LocalDateTime scheduledAt;

    private Integer durationMinutes;

    @NotBlank
    private String locationOrLink;

    private String interviewerName;
    private String interviewerEmail;
}
