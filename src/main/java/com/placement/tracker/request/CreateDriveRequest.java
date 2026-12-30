package com.placement.tracker.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateDriveRequest {

    @NotNull
    private Long companyId;

    @NotBlank
    private String jobRole;

    private String jobDescription;

    @NotBlank
    private String jobType;

    private String location;
    private Double ctcOffered;
    private Double stipend;

    @DecimalMin("0.0")
    private Double minCgpa;

    @Min(0)
    private Integer maxBacklogs;

    private String eligibleDepartments;
    private String eligibleBatches;
    private String eligibleCourses;
    private String eligibleGraduationYears;
    private String requiredDocuments;
    private LocalDate applicationStartDate;

    @NotNull
    private LocalDate registrationDeadline;

    @NotNull
    private LocalDate driveDate;

    private String skillsRequired;
    private String bondDetails;
    private Integer serviceAgreementMonths;
    private String roundsInfo;
    private Integer maxApplications;
}
