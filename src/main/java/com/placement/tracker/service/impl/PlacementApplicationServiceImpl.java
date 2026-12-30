package com.placement.tracker.service.impl;

import com.placement.tracker.request.UpdateApplicationStatusRequest;
import com.placement.tracker.dto.response.ApplicationResponse;
import com.placement.tracker.dto.response.ApplicationStatusHistoryResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.*;
import com.placement.tracker.enums.ApplicationStatus;
import com.placement.tracker.enums.DriveStatus;
import com.placement.tracker.exception.BadRequestException;
import com.placement.tracker.exception.DuplicateResourceException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.*;
import com.placement.tracker.service.EmailService;
import com.placement.tracker.service.NotificationService;
import com.placement.tracker.service.PlacementApplicationService;
import com.placement.tracker.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class PlacementApplicationServiceImpl implements PlacementApplicationService {

    private final PlacementApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final StudentRepository studentRepository;
    private final PlacementDriveRepository driveRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final SystemSettingService settingService;

    private static final Set<ApplicationStatus> TERMINAL_STATUSES = Set.of(
            ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN,
            ApplicationStatus.OFFER_ACCEPTED, ApplicationStatus.OFFER_REJECTED,
            ApplicationStatus.OFFER_DECLINED
    );

    @Override
    @CacheEvict(value = {"adminDashboard", "upcomingDrives"}, allEntries = true)
    public ApplicationResponse applyToDrive(Long studentUserId, Long driveId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));

        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive", driveId));

        validateEligibility(student, drive);

        if (applicationRepository.existsByStudentIdAndDriveId(student.getId(), driveId)) {
            throw new DuplicateResourceException("You have already applied to this drive.");
        }

        if (drive.getMaxApplications() != null) {
            long current = driveRepository.countApplicationsByDriveId(driveId);
            if (current >= drive.getMaxApplications()) {
                throw new BadRequestException("This drive has reached its maximum number of applications.");
            }
        }

        PlacementApplication application = PlacementApplication.builder()
                .student(student)
                .drive(drive)
                .status(ApplicationStatus.APPLIED)
                .build();

        application = applicationRepository.save(application);

        historyRepository.save(ApplicationStatusHistory.builder()
                .application(application)
                .fromStatus(null)
                .toStatus(ApplicationStatus.APPLIED)
                .changedBy(student.getUser())
                .remarks("Application submitted by student")
                .build());

        notificationService.sendNotification(
                studentUserId,
                "Application Submitted",
                "Your application to " + drive.getCompany().getName() + " for " + drive.getJobRole()
                        + " was submitted successfully.",
                "APPLICATION_UPDATE",
                application.getId());

        emailService.sendDriveRegistrationConfirmation(
                student.getUser().getEmail(), student.getUser().getName(),
                drive.getCompany().getName(), drive.getJobRole(),
                drive.getDriveDate() == null ? "TBA" : drive.getDriveDate().toString());

        return toResponse(application);
    }

    @Override
    @CacheEvict(value = {"adminDashboard", "upcomingDrives"}, allEntries = true)
    public void withdrawApplication(Long studentUserId, Long applicationId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));

        PlacementApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));

        if (!application.getStudent().getId().equals(student.getId())) {
            throw new ResourceNotFoundException("Application", applicationId);
        }

        if (TERMINAL_STATUSES.contains(application.getStatus())) {
            throw new BadRequestException("This application is already in a final state and cannot be withdrawn.");
        }

        ApplicationStatus prev = application.getStatus();
        application.setStatus(ApplicationStatus.WITHDRAWN);
        applicationRepository.save(application);

        historyRepository.save(ApplicationStatusHistory.builder()
                .application(application)
                .fromStatus(prev)
                .toStatus(ApplicationStatus.WITHDRAWN)
                .changedBy(student.getUser())
                .remarks("Application withdrawn by student")
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> getApplicationsByStudent(Long studentId, int page, int size) {
        Page<PlacementApplication> result = applicationRepository.findByStudentId(
                studentId, PageRequest.of(page, size, Sort.by("appliedAt").descending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> getApplicationsByDrive(Long driveId, int page, int size,
                                                                      ApplicationStatus status) {
        Page<PlacementApplication> result = (status == null)
                ? applicationRepository.findByDriveId(driveId, PageRequest.of(page, size, Sort.by("appliedAt").descending()))
                : applicationRepository.findByDriveIdAndStatus(driveId, status,
                        PageRequest.of(page, size, Sort.by("appliedAt").descending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @CacheEvict(value = {"adminDashboard"}, allEntries = true)
    public ApplicationResponse updateApplicationStatus(Long applicationId,
                                                        UpdateApplicationStatusRequest request,
                                                        Long adminUserId) {
        PlacementApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        if (TERMINAL_STATUSES.contains(application.getStatus())
                && application.getStatus() != ApplicationStatus.REJECTED) {
            throw new BadRequestException("Cannot modify an application that is already " + application.getStatus());
        }

        ApplicationStatus prev = application.getStatus();
        application.setStatus(request.getStatus());
        if (request.getCurrentRound() != null) application.setCurrentRound(request.getCurrentRound());
        if (request.getAptitudeScore() != null) application.setAptitudeScore(request.getAptitudeScore());
        if (request.getAdminRemarks() != null) application.setAdminRemarks(request.getAdminRemarks());
        if (request.getRejectionReason() != null) application.setRejectionReason(request.getRejectionReason());
        if (request.getOfferCtc() != null) application.setOfferCtc(request.getOfferCtc());
        if (request.getOfferLetterUrl() != null) application.setOfferLetterUrl(request.getOfferLetterUrl());
        if (request.getInterviewDate() != null) application.setInterviewDate(request.getInterviewDate());
        application.setUpdatedBy(admin);

        application = applicationRepository.save(application);

        historyRepository.save(ApplicationStatusHistory.builder()
                .application(application)
                .fromStatus(prev)
                .toStatus(request.getStatus())
                .changedBy(admin)
                .remarks(request.getAdminRemarks())
                .build());

        notifyStudentOfStatusChange(application);

        return toResponse(application);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> getStatusSummaryForDrive(Long driveId) {
        List<Object[]> rows = applicationRepository.countByStatusForDrive(driveId);
        Map<String, Long> summary = new LinkedHashMap<>();
        for (Object[] row : rows) {
            summary.put(((ApplicationStatus) row[0]).name(), (Long) row[1]);
        }
        return summary;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationStatusHistoryResponse> getApplicationHistory(Long applicationId, Long requesterUserId, boolean isAdmin) {
        PlacementApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));
        if (!isAdmin && !application.getStudent().getUser().getId().equals(requesterUserId)) {
            throw new AccessDeniedException("You do not have permission to view this application's history.");
        }
        return historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId).stream()
                .map(h -> ApplicationStatusHistoryResponse.builder()
                        .id(h.getId())
                        .applicationId(applicationId)
                        .fromStatus(h.getFromStatus())
                        .toStatus(h.getToStatus())
                        .changedByName(h.getChangedBy() != null ? h.getChangedBy().getName() : "System")
                        .remarks(h.getRemarks())
                        .changedAt(h.getChangedAt())
                        .build())
                .toList();
    }

    private void validateEligibility(Student student, PlacementDrive drive) {
        if (Boolean.TRUE.equals(drive.getIsDeleted())) {
            throw new ResourceNotFoundException("Placement drive", drive.getId());
        }
        boolean requireVerifiedEmail = settingService.getBooleanValue("REQUIRE_VERIFIED_EMAIL_TO_APPLY", false);
        if (requireVerifiedEmail && !Boolean.TRUE.equals(student.getUser().getIsEmailVerified())) {
            throw new BadRequestException("Please verify your email address before applying to drives.");
        }
        if (Boolean.FALSE.equals(student.getIsPlacementEligible())) {
            throw new BadRequestException("You are currently not eligible for placements. Contact the placement office.");
        }
        if (Boolean.TRUE.equals(student.getIsPlaced())) {
            boolean allowDream = settingService.getBooleanValue("ALLOW_DREAM_OFFER_AFTER_PLACEMENT", true);
            if (!allowDream) {
                throw new BadRequestException("You have already been placed and cannot apply to new drives.");
            }
            double dreamMultiplier = settingService.getDoubleValue("DREAM_OFFER_MIN_MULTIPLIER", 1.5);
            if (student.getPlacedCtc() == null || drive.getCtcOffered() == null
                    || drive.getCtcOffered() < student.getPlacedCtc() * dreamMultiplier) {
                throw new BadRequestException("Placed students may only apply to dream drives offering at least "
                        + dreamMultiplier + "x their current CTC.");
            }
        }
        if (drive.getStatus() != DriveStatus.REGISTRATION_OPEN && drive.getStatus() != DriveStatus.PUBLISHED) {
            throw new BadRequestException("Registration is not currently open for this drive.");
        }
        if (drive.getApplicationStartDate() != null && drive.getApplicationStartDate().isAfter(LocalDate.now())) {
            throw new BadRequestException("Applications for this drive have not opened yet.");
        }
        if (drive.getRegistrationDeadline() != null && drive.getRegistrationDeadline().isBefore(LocalDate.now())) {
            throw new BadRequestException("The registration deadline for this drive has passed.");
        }
        if (drive.getMinCgpa() != null && (student.getCgpa() == null || student.getCgpa() < drive.getMinCgpa())) {
            throw new BadRequestException("Your CGPA does not meet the minimum requirement of " + drive.getMinCgpa());
        }
        if (drive.getMaxBacklogs() != null) {
            int backlogs = student.getBacklogs() == null ? 0 : student.getBacklogs();
            if (backlogs > drive.getMaxBacklogs()) {
                throw new BadRequestException("Your active backlog count exceeds the allowed limit for this drive.");
            }
        }
        if (drive.getEligibleDepartments() != null && !drive.getEligibleDepartments().isBlank()
                && !drive.getEligibleDepartments().equalsIgnoreCase("ALL")) {
            boolean deptMatch = Arrays.stream(drive.getEligibleDepartments().split(","))
                    .map(String::trim)
                    .anyMatch(d -> d.equalsIgnoreCase(student.getDepartment()));
            if (!deptMatch) {
                throw new BadRequestException("Your department is not eligible for this drive.");
            }
        }
        if (drive.getEligibleBatches() != null && !drive.getEligibleBatches().isBlank()) {
            boolean batchMatch = Arrays.stream(drive.getEligibleBatches().split(","))
                    .map(String::trim)
                    .anyMatch(b -> b.equalsIgnoreCase(student.getBatch()));
            if (!batchMatch) {
                throw new BadRequestException("Your batch is not eligible for this drive.");
            }
        }
    }

    private void notifyStudentOfStatusChange(PlacementApplication application) {
        Long studentUserId = application.getStudent().getUser().getId();
        String companyName = application.getDrive().getCompany().getName();
        String role = application.getDrive().getJobRole();
        String status = application.getStatus().name();

        notificationService.sendNotification(
                studentUserId,
                "Application Update: " + companyName,
                "Your application for " + role + " at " + companyName + " is now: " + status.replace("_", " "),
                "APPLICATION_UPDATE",
                application.getId());

        String studentEmail = application.getStudent().getUser().getEmail();
        String studentName = application.getStudent().getUser().getName();

        if (application.getStatus() == ApplicationStatus.OFFER_RECEIVED) {
            emailService.sendOfferCongratulatoryEmail(
                    studentEmail, studentName, companyName, role, application.getOfferCtc());
        } else {
            emailService.sendApplicationStatusUpdate(studentEmail, studentName, companyName, role, status);
        }
    }

    private ApplicationResponse toResponse(PlacementApplication a) {
        return ApplicationResponse.builder()
                .id(a.getId())
                .studentId(a.getStudent().getId())
                .studentName(a.getStudent().getUser().getName())
                .rollNumber(a.getStudent().getRollNumber())
                .department(a.getStudent().getDepartment())
                .driveId(a.getDrive().getId())
                .companyName(a.getDrive().getCompany().getName())
                .jobRole(a.getDrive().getJobRole())
                .jobType(a.getDrive().getJobType())
                .status(a.getStatus())
                .currentRound(a.getCurrentRound())
                .aptitudeScore(a.getAptitudeScore())
                .adminRemarks(a.getAdminRemarks())
                .studentNotes(a.getStudentNotes())
                .offerLetterUrl(a.getOfferLetterUrl())
                .offerCtc(a.getOfferCtc())
                .rejectionReason(a.getRejectionReason())
                .interviewDate(a.getInterviewDate())
                .appliedAt(a.getAppliedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}
