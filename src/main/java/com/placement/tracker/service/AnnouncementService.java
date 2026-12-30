package com.placement.tracker.service;

import com.placement.tracker.request.CreateAnnouncementRequest;
import com.placement.tracker.dto.response.AnnouncementResponse;
import com.placement.tracker.dto.response.PagedResponse;

import java.util.List;

public interface AnnouncementService {
    AnnouncementResponse createAnnouncement(CreateAnnouncementRequest request, Long adminUserId);
    PagedResponse<AnnouncementResponse> getGlobalAnnouncements(int page, int size);
    List<AnnouncementResponse> getAnnouncementsForDrive(Long driveId);
    AnnouncementResponse getAnnouncementById(Long id);
    void deleteAnnouncement(Long id);
    AnnouncementResponse toggleActive(Long id);
}
