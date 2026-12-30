package com.placement.tracker.service;

import com.placement.tracker.request.MarkPlacedRequest;
import com.placement.tracker.request.UpdateEligibilityRequest;
import com.placement.tracker.dto.response.AdminDashboardResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.dto.response.StudentProfileResponse;

import jakarta.servlet.http.HttpServletResponse;

public interface AdminService {
    AdminDashboardResponse getDashboardStats();
    PagedResponse<StudentProfileResponse> getAllStudents(String department, String batch,
                                                         Boolean isPlaced, String search,
                                                         String sortBy, String sortDir,
                                                         int page, int size);
    StudentProfileResponse getStudentById(Long studentId);
    StudentProfileResponse updateEligibility(Long studentId, UpdateEligibilityRequest request);
    StudentProfileResponse markStudentPlaced(Long studentId, MarkPlacedRequest request);
    void exportStudentsToExcel(HttpServletResponse response);
    void exportPlacementReportToPdf(HttpServletResponse response);
}
