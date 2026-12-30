package com.placement.tracker.dto.response;

import com.placement.tracker.enums.DriveStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DriveResponse {
    private Long id;
    private Long companyId;
    private String companyName;
    private String companyLogoUrl;
    private String companyIndustry;
    private String jobRole;
    private String jobDescription;
    private String jobType;
    private String location;
    private Double ctcOffered;
    private Double stipend;
    private Double minCgpa;
    private Integer maxBacklogs;
    private String eligibleDepartments;
    private String eligibleBatches;
    private String eligibleCourses;
    private String eligibleGraduationYears;
    private String requiredDocuments;
    private LocalDate applicationStartDate;
    private LocalDate registrationDeadline;
    private LocalDate driveDate;
    private String skillsRequired;
    private String bondDetails;
    private Integer serviceAgreementMonths;
    private DriveStatus status;
    private String roundsInfo;
    private Integer maxApplications;
    private long totalApplications;
    private LocalDateTime createdAt;
    private Boolean alreadyApplied;
}
