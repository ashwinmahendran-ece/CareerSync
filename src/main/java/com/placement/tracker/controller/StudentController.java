package com.placement.tracker.controller;

import com.placement.tracker.dto.response.*;
import com.placement.tracker.enums.DocumentType;
import com.placement.tracker.request.CreateInterviewExperienceRequest;
import com.placement.tracker.request.RespondOfferRequest;
import com.placement.tracker.request.UpdateStudentProfileRequest;
import com.placement.tracker.service.*;
import com.placement.tracker.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/student")
@Validated
@PreAuthorize("hasRole('STUDENT')")
@Tag(name = "Student Portal", description = "Student profile, documents, eligible drives, applications, interviews, offers, and notifications")
public class StudentController {

    private final StudentService studentService;
    private final PlacementDriveService driveService;
    private final PlacementApplicationService applicationService;
    private final StudentDocumentService documentService;
    private final InterviewScheduleService interviewService;
    private final OfferService offerService;
    private final NotificationService notificationService;
    private final AnnouncementService announcementService;
    private final InterviewExperienceService interviewExperienceService;

    public StudentController(StudentService studentService,
                             PlacementDriveService driveService,
                             PlacementApplicationService applicationService,
                             StudentDocumentService documentService,
                             InterviewScheduleService interviewService,
                             OfferService offerService,
                             NotificationService notificationService,
                             AnnouncementService announcementService,
                             InterviewExperienceService interviewExperienceService) {
        this.studentService = studentService;
        this.driveService = driveService;
        this.applicationService = applicationService;
        this.documentService = documentService;
        this.interviewService = interviewService;
        this.offerService = offerService;
        this.notificationService = notificationService;
        this.announcementService = announcementService;
        this.interviewExperienceService = interviewExperienceService;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get current student profile")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> getProfile() {
        return ResponseEntity.ok(ApiResponse.ok(studentService.getProfile(SecurityUtils.getCurrentUserId())));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update current student profile")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> updateProfile(
            @Valid @RequestBody UpdateStudentProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated",
                studentService.updateProfile(SecurityUtils.getCurrentUserId(), request)));
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get student placement dashboard summary")
    public ResponseEntity<ApiResponse<StudentDashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(studentService.getDashboardStats(SecurityUtils.getCurrentUserId())));
    }

    @PostMapping(value = "/resume", consumes = "multipart/form-data")
    @Operation(summary = "Upload student PDF resume")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadResume(@RequestParam("file") MultipartFile file) {
        String url = studentService.uploadResume(SecurityUtils.getCurrentUserId(), file);
        return ResponseEntity.ok(ApiResponse.ok("Resume uploaded", Map.of("resumeUrl", url)));
    }

    // ── Documents ──────────────────────────────────────────────────────

    @GetMapping("/documents")
    @Operation(summary = "List student's uploaded documents")
    public ResponseEntity<ApiResponse<List<StudentDocumentResponse>>> getMyDocuments() {
        return ResponseEntity.ok(ApiResponse.ok(documentService.getMyDocuments(SecurityUtils.getCurrentUserId())));
    }

    @PostMapping(value = "/documents", consumes = "multipart/form-data")
    @Operation(summary = "Upload a student document (PDF, PNG, JPEG)")
    public ResponseEntity<ApiResponse<StudentDocumentResponse>> uploadDocument(
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam("file") MultipartFile file) {
        StudentDocumentResponse uploaded = documentService.uploadDocument(
                SecurityUtils.getCurrentUserId(), documentType, title, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Document uploaded", uploaded));
    }

    @DeleteMapping("/documents/{id}")
    @Operation(summary = "Delete a student's own document")
    public ResponseEntity<ApiResponse<MessageResponse>> deleteDocument(@PathVariable Long id) {
        documentService.deleteMyDocument(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Document deleted", MessageResponse.ok("Document deleted.")));
    }

    // ── Applications & Drives ──────────────────────────────────────────

    @GetMapping("/applications")
    @Operation(summary = "List current student's placement applications")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationResponse>>> getMyApplications(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        PagedResponse<ApplicationResponse> paged = studentService.getMyApplications(
                SecurityUtils.getCurrentUserId(), page, size);
        return ResponseEntity.ok(ApiResponse.paged("Student applications", paged));
    }

    @GetMapping("/applications/{applicationId}/history")
    @Operation(summary = "Get status audit trail for student's own application")
    public ResponseEntity<ApiResponse<List<ApplicationStatusHistoryResponse>>> getApplicationHistory(
            @PathVariable Long applicationId) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.getApplicationHistory(applicationId, SecurityUtils.getCurrentUserId(), false)));
    }

    @PostMapping("/drives/{driveId}/apply")
    @Operation(summary = "Apply to an eligible placement drive")
    public ResponseEntity<ApiResponse<ApplicationResponse>> applyToDrive(@PathVariable Long driveId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application submitted",
                        studentService.applyToDrive(SecurityUtils.getCurrentUserId(), driveId)));
    }

    @DeleteMapping("/applications/{applicationId}")
    @Operation(summary = "Withdraw a non-terminal application")
    public ResponseEntity<ApiResponse<MessageResponse>> withdrawApplication(@PathVariable Long applicationId) {
        studentService.withdrawApplication(SecurityUtils.getCurrentUserId(), applicationId);
        return ResponseEntity.ok(ApiResponse.ok("Application withdrawn",
                MessageResponse.ok("Application withdrawn successfully.")));
    }

    @GetMapping("/drives/eligible")
    @Operation(summary = "List open placement drives the student is eligible for")
    public ResponseEntity<ApiResponse<List<DriveResponse>>> getEligibleDrives() {
        return ResponseEntity.ok(ApiResponse.ok(driveService.getEligibleDrivesForStudent(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/drives/{id}")
    @Operation(summary = "Get drive details for student")
    public ResponseEntity<ApiResponse<DriveResponse>> getDriveDetails(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(driveService.getDriveById(id, SecurityUtils.getCurrentUserId())));
    }

    // ── Interviews & Offers ────────────────────────────────────────────

    @GetMapping("/interviews")
    @Operation(summary = "List scheduled interviews for current student")
    public ResponseEntity<ApiResponse<List<InterviewScheduleResponse>>> getMyInterviews() {
        return ResponseEntity.ok(ApiResponse.ok(interviewService.getMyInterviews(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/offers")
    @Operation(summary = "List offers received by current student")
    public ResponseEntity<ApiResponse<List<OfferResponse>>> getMyOffers() {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getMyOffers(SecurityUtils.getCurrentUserId())));
    }

    @PostMapping("/offers/{offerId}/respond")
    @Operation(summary = "Accept or decline a placement offer")
    public ResponseEntity<ApiResponse<OfferResponse>> respondToOffer(
            @PathVariable Long offerId, @Valid @RequestBody RespondOfferRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Offer response recorded",
                offerService.respondToOffer(offerId, request, SecurityUtils.getCurrentUserId())));
    }

    // ── Notifications & Announcements ──────────────────────────────────

    @GetMapping("/notifications")
    @Operation(summary = "List paginated notifications for student")
    public ResponseEntity<ApiResponse<PagedResponse<NotificationResponse>>> getNotifications(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        PagedResponse<NotificationResponse> paged = notificationService.getNotificationsForUser(
                SecurityUtils.getCurrentUserId(), page, size);
        return ResponseEntity.ok(ApiResponse.paged("Notifications", paged));
    }

    @GetMapping("/notifications/unread-count")
    @Operation(summary = "Count unread notifications")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount() {
        return ResponseEntity.ok(ApiResponse.ok(
                Map.of("count", notificationService.countUnread(SecurityUtils.getCurrentUserId()))));
    }

    @PutMapping("/notifications/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<ApiResponse<MessageResponse>> markAllNotificationsRead() {
        notificationService.markAllRead(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read.",
                MessageResponse.ok("All notifications marked as read.")));
    }

    @PutMapping("/notifications/{id}/read")
    @Operation(summary = "Mark one notification as read")
    public ResponseEntity<ApiResponse<MessageResponse>> markNotificationRead(@PathVariable Long id) {
        notificationService.markOneRead(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read.",
                MessageResponse.ok("Notification marked as read.")));
    }

    @GetMapping("/announcements")
    @Operation(summary = "List global placement announcements")
    public ResponseEntity<ApiResponse<PagedResponse<AnnouncementResponse>>> getAnnouncements(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.paged("Announcements",
                announcementService.getGlobalAnnouncements(page, size)));
    }

    @PostMapping("/interview-experiences")
    @Operation(summary = "Submit an interview experience for moderation")
    public ResponseEntity<ApiResponse<InterviewExperienceResponse>> submitInterviewExperience(
            @Valid @RequestBody CreateInterviewExperienceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Interview experience submitted",
                        interviewExperienceService.submit(SecurityUtils.getCurrentUserId(), request)));
    }
}
