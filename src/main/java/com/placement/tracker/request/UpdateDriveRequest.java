package com.placement.tracker.request;

import com.placement.tracker.enums.DriveStatus;
import lombok.Data;

import java.time.LocalDate;

@Data
public class UpdateDriveRequest {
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
    private String roundsInfo;
    private Integer maxApplications;
    private DriveStatus status;
}
