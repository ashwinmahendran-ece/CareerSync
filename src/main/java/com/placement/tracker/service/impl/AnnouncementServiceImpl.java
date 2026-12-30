package com.placement.tracker.service.impl;

import com.placement.tracker.request.CreateAnnouncementRequest;
import com.placement.tracker.dto.response.AnnouncementResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.Announcement;
import com.placement.tracker.entity.PlacementDrive;
import com.placement.tracker.entity.User;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.AnnouncementRepository;
import com.placement.tracker.repository.PlacementDriveRepository;
import com.placement.tracker.repository.UserRepository;
import com.placement.tracker.service.AnnouncementService;
import com.placement.tracker.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final PlacementDriveRepository driveRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Override
    public AnnouncementResponse createAnnouncement(CreateAnnouncementRequest request, Long adminUserId) {
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        PlacementDrive drive = null;
        if (Boolean.FALSE.equals(request.getIsGlobal())) {
            if (request.getDriveId() == null) {
                throw new com.placement.tracker.exception.BadRequestException(
                        "A drive-specific announcement requires a driveId.");
            }
            drive = driveRepository.findById(request.getDriveId())
                    .orElseThrow(() -> new ResourceNotFoundException("Placement drive", request.getDriveId()));
        }

        Announcement announcement = Announcement.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .isGlobal(Boolean.TRUE.equals(request.getIsGlobal()))
                .drive(drive)
                .createdBy(admin)
                .targetDepartments(request.getTargetDepartments())
                .build();

        announcement = announcementRepository.save(announcement);

        if (Boolean.TRUE.equals(announcement.getIsGlobal())) {
            notificationService.broadcastToDepartment(
                    request.getTargetDepartments(), // null/blank => StudentRepository treats as "all" via Pageable.unpaged + no filter
                    announcement.getTitle(), announcement.getContent(), "ANNOUNCEMENT");
        }

        return toResponse(announcement);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AnnouncementResponse> getGlobalAnnouncements(int page, int size) {
        Page<Announcement> result = announcementRepository.findGlobalAnnouncements(PageRequest.of(page, size));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAnnouncementsForDrive(Long driveId) {
        return announcementRepository.findActiveForDrive(driveId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AnnouncementResponse getAnnouncementById(Long id) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement", id));
        return toResponse(a);
    }

    @Override
    public void deleteAnnouncement(Long id) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement", id));
        announcementRepository.delete(a);
    }

    @Override
    public AnnouncementResponse toggleActive(Long id) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement", id));
        a.setIsActive(!Boolean.TRUE.equals(a.getIsActive()));
        return toResponse(announcementRepository.save(a));
    }

    private AnnouncementResponse toResponse(Announcement a) {
        return AnnouncementResponse.builder()
                .id(a.getId())
                .title(a.getTitle())
                .content(a.getContent())
                .isGlobal(a.getIsGlobal())
                .driveId(a.getDrive() == null ? null : a.getDrive().getId())
                .driveName(a.getDrive() == null ? null : a.getDrive().getJobRole())
                .createdByName(a.getCreatedBy().getName())
                .targetDepartments(a.getTargetDepartments())
                .isActive(a.getIsActive())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
