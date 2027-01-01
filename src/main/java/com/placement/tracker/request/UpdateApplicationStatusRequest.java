package com.placement.tracker.request;

import com.placement.tracker.enums.ApplicationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateApplicationStatusRequest {

    @NotNull
    private ApplicationStatus status;

    @Size(max = 120)
    private String currentRound;

    @DecimalMin("0.0")
    private Double aptitudeScore;

    @Size(max = 2000)
    private String adminRemarks;

    @Size(max = 2000)
    private String rejectionReason;

    @DecimalMin("0.0")
    private Double offerCtc;

    @Size(max = 500)
    private String offerLetterUrl;

    private LocalDateTime interviewDate;
}
