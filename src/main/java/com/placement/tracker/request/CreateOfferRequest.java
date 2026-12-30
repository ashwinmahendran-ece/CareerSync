package com.placement.tracker.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateOfferRequest {
    @NotNull
    private Long applicationId;

    private String roleTitle;

    @NotNull @DecimalMin("0.0")
    private Double ctc;

    private Double baseSalary;
    private Double joiningBonus;
    private String location;
    private LocalDate joiningDate;
    private LocalDate offerExpiryDate;
    private String offerLetterUrl;
    private String adminRemarks;
}
