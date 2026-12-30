package com.placement.tracker.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class MarkPlacedRequest {

    @NotBlank
    private String placedCompany;

    @NotNull
    private Double placedCtc;

    private LocalDate placedDate;
}
