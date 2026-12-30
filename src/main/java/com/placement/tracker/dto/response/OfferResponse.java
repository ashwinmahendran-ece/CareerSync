package com.placement.tracker.dto.response;

import com.placement.tracker.enums.OfferStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OfferResponse {
    private Long id;
    private Long applicationId;
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private Long driveId;
    private String companyName;
    private String roleTitle;
    private Double ctc;
    private Double baseSalary;
    private Double joiningBonus;
    private String location;
    private LocalDate joiningDate;
    private LocalDate offerExpiryDate;
    private String offerLetterUrl;
    private OfferStatus status;
    private String studentRemarks;
    private String adminRemarks;
    private LocalDateTime respondedAt;
    private LocalDateTime createdAt;
}
