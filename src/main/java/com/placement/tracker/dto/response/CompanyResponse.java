package com.placement.tracker.dto.response;

import com.placement.tracker.enums.VerificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CompanyResponse {
    private Long id;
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
    private VerificationStatus verificationStatus;
    private String verificationRemarks;
    private LocalDateTime verifiedAt;
    private Boolean isActive;
    private long totalDrives;
    private LocalDateTime createdAt;
}
