package com.placement.tracker.request;

import com.placement.tracker.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateApplicationStatusRequest {

    @NotNull
    private ApplicationStatus status;

    private String currentRound;
    private Double aptitudeScore;
    private String adminRemarks;
    private String rejectionReason;
    private Double offerCtc;
    private String offerLetterUrl;
    private LocalDateTime interviewDate;
}
