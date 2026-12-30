package com.placement.tracker.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class InterviewExperienceResponse {
    private Long id;
    private Long studentId;
    private String studentName;
    private String department;
    private Long companyId;
    private String companyName;
    private String jobRole;
    private Integer experienceYear;
    private String content;
    private String difficultyLevel;
    private String outcome;
    private Boolean isApproved;
    private Integer upvotes;
    private LocalDateTime createdAt;
}
