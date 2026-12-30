package com.placement.tracker.service.impl;

import com.placement.tracker.dto.response.InterviewScheduleResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.*;
import com.placement.tracker.enums.ApplicationStatus;
import com.placement.tracker.enums.InterviewRoundType;
import com.placement.tracker.enums.InterviewStatus;
import com.placement.tracker.exception.BadRequestException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.*;
import com.placement.tracker.request.InterviewScheduleRequest;
import com.placement.tracker.request.UpdateInterviewRequest;
import com.placement.tracker.service.EmailService;
import com.placement.tracker.service.InterviewScheduleService;
import com.placement.tracker.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class InterviewScheduleServiceImpl implements InterviewScheduleService {

    private final InterviewScheduleRepository interviewRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Override
    public InterviewScheduleResponse scheduleInterview(InterviewScheduleRequest request, Long adminUserId) {
        PlacementApplication app = applicationRepository.findById(request.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application", request.getApplicationId()));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        if (app.getStatus() == ApplicationStatus.WITHDRAWN || app.getStatus() == ApplicationStatus.REJECTED) {
            throw new BadRequestException("Cannot schedule interview for a " + app.getStatus() + " application.");
        }

        InterviewSchedule schedule = InterviewSchedule.builder()
                .application(app)
                .roundNumber(request.getRoundNumber())
                .roundName(request.getRoundName())
                .roundType(request.getRoundType())
                .scheduledAt(request.getScheduledAt())
                .durationMinutes(request.getDurationMinutes() == null ? 60 : request.getDurationMinutes())
                .locationOrLink(request.getLocationOrLink())
                .interviewerName(request.getInterviewerName())
                .interviewerEmail(request.getInterviewerEmail())
                .status(InterviewStatus.SCHEDULED)
                .createdBy(admin)
                .build();
        schedule = interviewRepository.save(schedule);

        ApplicationStatus prevStatus = app.getStatus();
        ApplicationStatus nextStatus = (request.getRoundType() == InterviewRoundType.APTITUDE_TEST
                || request.getRoundType() == InterviewRoundType.CODING_TEST)
                ? ApplicationStatus.APTITUDE_TEST
                : ApplicationStatus.INTERVIEW_SCHEDULED;

        app.setStatus(nextStatus);
        app.setCurrentRound(request.getRoundName());
        app.setInterviewDate(request.getScheduledAt());
        app.setUpdatedBy(admin);
        applicationRepository.save(app);

        historyRepository.save(ApplicationStatusHistory.builder()
                .application(app)
                .fromStatus(prevStatus)
                .toStatus(nextStatus)
                .changedBy(admin)
                .remarks("Scheduled " + request.getRoundName() + " at " + request.getScheduledAt())
                .build());

        Long studentUserId = app.getStudent().getUser().getId();
        String companyName = app.getDrive().getCompany().getName();
        notificationService.sendNotification(
                studentUserId,
                "Interview Scheduled: " + companyName,
                request.getRoundName() + " for " + app.getDrive().getJobRole() + " at " + companyName
                        + " is scheduled on " + request.getScheduledAt() + " (" + request.getLocationOrLink() + ").",
                "INTERVIEW_SCHEDULED",
                schedule.getId());

        emailService.sendGenericEmail(
                app.getStudent().getUser().getEmail(),
                "Interview Scheduled: " + companyName + " - " + request.getRoundName(),
                "<p>Hi " + app.getStudent().getUser().getName() + ",</p>"
                        + "<p>Your <strong>" + request.getRoundName() + "</strong> for <strong>"
                        + app.getDrive().getJobRole() + "</strong> at <strong>" + companyName
                        + "</strong> has been scheduled.</p>"
                        + "<p><strong>Date & Time:</strong> " + request.getScheduledAt() + "</p>"
                        + "<p><strong>Location / Link:</strong> " + request.getLocationOrLink() + "</p>");

        return toResponse(schedule);
    }

    @Override
    public InterviewScheduleResponse updateInterview(Long interviewId, UpdateInterviewRequest request, Long adminUserId) {
        InterviewSchedule schedule = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview schedule", interviewId));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        schedule.setStatus(request.getStatus());
        if (request.getScheduledAt() != null) {
            schedule.setScheduledAt(request.getScheduledAt());
            schedule.getApplication().setInterviewDate(request.getScheduledAt());
        }
        if (request.getLocationOrLink() != null) schedule.setLocationOrLink(request.getLocationOrLink());
        if (request.getScore() != null) schedule.setScore(request.getScore());
        if (request.getFeedback() != null) schedule.setFeedback(request.getFeedback());
        schedule = interviewRepository.save(schedule);

        PlacementApplication app = schedule.getApplication();
        if (request.getStatus() == InterviewStatus.FAILED) {
            ApplicationStatus prev = app.getStatus();
            app.setStatus(ApplicationStatus.REJECTED);
            app.setRejectionReason(request.getFeedback() != null ? request.getFeedback() : "Did not clear " + schedule.getRoundName());
            app.setUpdatedBy(admin);
            applicationRepository.save(app);
            historyRepository.save(ApplicationStatusHistory.builder()
                    .application(app)
                    .fromStatus(prev)
                    .toStatus(ApplicationStatus.REJECTED)
                    .changedBy(admin)
                    .remarks("Failed round: " + schedule.getRoundName())
                    .build());
        }

        notificationService.sendNotification(
                app.getStudent().getUser().getId(),
                "Interview Update: " + app.getDrive().getCompany().getName(),
                schedule.getRoundName() + " status updated to " + request.getStatus().name()
                        + (request.getScheduledAt() != null ? " (Time: " + request.getScheduledAt() + ")" : ""),
                "INTERVIEW_UPDATE",
                schedule.getId());

        return toResponse(schedule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewScheduleResponse> getMyInterviews(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));
        return interviewRepository.findByStudentId(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewScheduleResponse> getInterviewsForApplication(Long applicationId, Long requesterUserId, boolean isAdmin) {
        PlacementApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));
        if (!isAdmin && !app.getStudent().getUser().getId().equals(requesterUserId)) {
            throw new AccessDeniedException("You do not have permission to view these interviews.");
        }
        return interviewRepository.findByApplicationIdOrderByRoundNumberAsc(applicationId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InterviewScheduleResponse> getInterviewsByDrive(Long driveId, int page, int size) {
        Page<InterviewSchedule> result = interviewRepository.findByDriveId(driveId, PageRequest.of(page, size));
        return PagedResponse.from(result.map(this::toResponse));
    }

    private InterviewScheduleResponse toResponse(InterviewSchedule i) {
        PlacementApplication app = i.getApplication();
        return InterviewScheduleResponse.builder()
                .id(i.getId())
                .applicationId(app.getId())
                .studentId(app.getStudent().getId())
                .studentName(app.getStudent().getUser().getName())
                .rollNumber(app.getStudent().getRollNumber())
                .driveId(app.getDrive().getId())
                .companyName(app.getDrive().getCompany().getName())
                .jobRole(app.getDrive().getJobRole())
                .roundNumber(i.getRoundNumber())
                .roundName(i.getRoundName())
                .roundType(i.getRoundType())
                .scheduledAt(i.getScheduledAt())
                .durationMinutes(i.getDurationMinutes())
                .locationOrLink(i.getLocationOrLink())
                .interviewerName(i.getInterviewerName())
                .interviewerEmail(i.getInterviewerEmail())
                .status(i.getStatus())
                .score(i.getScore())
                .feedback(i.getFeedback())
                .createdAt(i.getCreatedAt())
                .build();
    }
}
