package com.placement.tracker.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateCompanyRequest {

    @NotBlank
    private String name;

    private String description;
    private String websiteUrl;
    private String logoUrl;
    private String industry;
    private String headquarters;
    private String contactEmail;
    private String contactPerson;
    private String contactPhone;
    private String recruiterDesignation;
    private String companySize;
}
