package com.placement.tracker.service;

import com.placement.tracker.request.UpdateStudentProfileRequest;
import com.placement.tracker.dto.response.StudentDashboardResponse;
import com.placement.tracker.dto.response.StudentProfileResponse;
import com.placement.tracker.dto.response.ApplicationResponse;
import com.placement.tracker.dto.response.PagedResponse;
import org.springframework.web.multipart.MultipartFile;

public interface StudentService {
    StudentProfileResponse getProfile(Long userId);
    StudentProfileResponse updateProfile(Long userId, UpdateStudentProfileRequest request);
    StudentDashboardResponse getDashboardStats(Long userId);
    String uploadResume(Long userId, MultipartFile file);
    PagedResponse<ApplicationResponse> getMyApplications(Long userId, int page, int size);
    ApplicationResponse applyToDrive(Long userId, Long driveId);
    void withdrawApplication(Long userId, Long applicationId);
}
