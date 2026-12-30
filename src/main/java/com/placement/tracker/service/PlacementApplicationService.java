package com.placement.tracker.service;

import com.placement.tracker.request.UpdateApplicationStatusRequest;
import com.placement.tracker.dto.response.ApplicationResponse;
import com.placement.tracker.dto.response.ApplicationStatusHistoryResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.enums.ApplicationStatus;

import java.util.List;
import java.util.Map;

public interface PlacementApplicationService {
    ApplicationResponse applyToDrive(Long studentUserId, Long driveId);
    void withdrawApplication(Long studentUserId, Long applicationId);
    PagedResponse<ApplicationResponse> getApplicationsByStudent(Long studentId, int page, int size);
    PagedResponse<ApplicationResponse> getApplicationsByDrive(Long driveId, int page, int size,
                                                               ApplicationStatus status);
    ApplicationResponse updateApplicationStatus(Long applicationId,
                                                UpdateApplicationStatusRequest request,
                                                Long adminUserId);
    Map<String, Long> getStatusSummaryForDrive(Long driveId);
    List<ApplicationStatusHistoryResponse> getApplicationHistory(Long applicationId, Long requesterUserId, boolean isAdmin);
}
