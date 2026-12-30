package com.placement.tracker.request;

import com.placement.tracker.enums.InterviewStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateInterviewRequest {
    @NotNull
    private InterviewStatus status;
    private LocalDateTime scheduledAt;
    private String locationOrLink;
    private Double score;
    private String feedback;
}
