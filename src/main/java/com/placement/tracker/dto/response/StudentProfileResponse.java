package com.placement.tracker.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StudentProfileResponse {
    private Long id;
    private Long userId;
    private String name;
    private String email;
    private String rollNumber;
    private String department;
    private String course;
    private Integer graduationYear;
    private String batch;
    private Integer semester;
    private Double cgpa;
    private Double tenthPercentage;
    private Double twelfthPercentage;
    private Integer backlogs;
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private String gender;
    private String address;
    private String linkedinUrl;
    private String githubUrl;
    private String portfolioUrl;
    private String resumeUrl;
    private String skills;
    private Boolean isPlacementEligible;
    private Boolean isPlaced;
    private String placedCompany;
    private Double placedCtc;
    private LocalDate placedDate;
    private String profilePicture;
    private LocalDateTime createdAt;
}
