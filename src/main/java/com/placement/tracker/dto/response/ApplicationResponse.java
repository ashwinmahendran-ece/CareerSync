package com.placement.tracker.dto.response;

import com.placement.tracker.enums.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ApplicationResponse {
    private Long id;
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private String department;
    private Long driveId;
    private String companyName;
    private String jobRole;
    private String jobType;
    private ApplicationStatus status;
    private String currentRound;
    private Double aptitudeScore;
    private String adminRemarks;
    private String studentNotes;
    private String offerLetterUrl;
    private Double offerCtc;
    private String rejectionReason;
    private LocalDateTime interviewDate;
    private LocalDateTime appliedAt;
    private LocalDateTime updatedAt;
}
