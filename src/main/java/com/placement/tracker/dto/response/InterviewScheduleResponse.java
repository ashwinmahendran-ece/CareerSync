package com.placement.tracker.dto.response;

import com.placement.tracker.enums.InterviewRoundType;
import com.placement.tracker.enums.InterviewStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class InterviewScheduleResponse {
    private Long id;
    private Long applicationId;
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private Long driveId;
    private String companyName;
    private String jobRole;
    private Integer roundNumber;
    private String roundName;
    private InterviewRoundType roundType;
    private LocalDateTime scheduledAt;
    private Integer durationMinutes;
    private String locationOrLink;
    private String interviewerName;
    private String interviewerEmail;
    private InterviewStatus status;
    private Double score;
    private String feedback;
    private LocalDateTime createdAt;
}
