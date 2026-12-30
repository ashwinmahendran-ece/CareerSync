package com.placement.tracker.service;

import com.placement.tracker.request.CreateDriveRequest;
import com.placement.tracker.request.UpdateDriveRequest;
import com.placement.tracker.dto.response.DriveResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.enums.DriveStatus;

import java.util.List;

public interface PlacementDriveService {
    PagedResponse<DriveResponse> getAllDrives(int page, int size, DriveStatus status, String search, String sortBy, String sortDir);
    DriveResponse getDriveById(Long id);
    DriveResponse getDriveById(Long id, Long studentUserId);
    List<DriveResponse> getEligibleDrivesForStudent(Long userId);
    DriveResponse createDrive(CreateDriveRequest request, Long adminUserId);
    DriveResponse updateDrive(Long id, UpdateDriveRequest request);
    void deleteDrive(Long id);
    DriveResponse updateDriveStatus(Long id, DriveStatus status);
    List<DriveResponse> getUpcomingDrives();
}
