package com.placement.tracker.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class RegisterStudentRequest {

    @NotBlank
    private String name;

    @NotBlank @Email
    private String email;

    @NotBlank @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @NotBlank
    private String rollNumber;

    @NotBlank
    private String department;

    private String course;

    private Integer graduationYear;

    @NotBlank
    private String batch;

    @Min(1) @Max(8)
    private Integer semester;

    @DecimalMin("0.0") @DecimalMax("10.0")
    private Double cgpa;

    @DecimalMin("0.0") @DecimalMax("100.0")
    private Double tenthPercentage;

    @DecimalMin("0.0") @DecimalMax("100.0")
    private Double twelfthPercentage;

    private String phoneNumber;

    private LocalDate dateOfBirth;

    private String gender;
}
