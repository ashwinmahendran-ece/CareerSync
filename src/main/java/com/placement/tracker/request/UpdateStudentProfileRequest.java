package com.placement.tracker.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.time.LocalDate;

@Data
public class UpdateStudentProfileRequest {

    private String name;
    private String course;
    private Integer graduationYear;
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private String gender;
    private String address;

    @DecimalMin("0.0") @DecimalMax("10.0")
    private Double cgpa;

    @Min(0)
    private Integer backlogs;

    @Min(1) @Max(8)
    private Integer semester;

    private String skills;
    private String linkedinUrl;
    private String githubUrl;
    private String portfolioUrl;
}
