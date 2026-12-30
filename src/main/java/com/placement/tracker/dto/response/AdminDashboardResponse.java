package com.placement.tracker.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AdminDashboardResponse {
    private long totalStudents;
    private long placedStudents;
    private long unplacedEligibleStudents;
    private long totalDrives;
    private long activeDrives;
    private long totalCompanies;
    private long totalApplications;
    private double placementPercentage;
    private Double averageCTC;
    private Double highestCTC;
    private Map<String, Long> placedByDepartment;
    private Map<String, Long> applicationsByStatus;
}
