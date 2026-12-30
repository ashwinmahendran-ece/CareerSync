package com.placement.tracker.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StudentDashboardResponse {
    private long totalApplied;
    private long shortlisted;
    private long offersReceived;
    private long rejected;
    private long eligibleDrives;
    private boolean isPlaced;
    private String placedCompany;
    private Double placedCtc;
}
