package com.placement.tracker.controller;

import com.placement.tracker.config.BoundedLruCacheManager;
import com.placement.tracker.dto.response.*;
import com.placement.tracker.enums.ApplicationStatus;
import com.placement.tracker.enums.DriveStatus;
import com.placement.tracker.enums.OfferStatus;
import com.placement.tracker.enums.VerificationStatus;
import com.placement.tracker.request.*;
import com.placement.tracker.service.*;
import com.placement.tracker.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@Validated
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin Portal", description = "Admin/TPO management of students, companies, drives, applications, interviews, offers, reports, and cache")
public class AdminController {

    private final AdminService adminService;
    private final PlacementDriveService driveService;
    private final PlacementApplicationService applicationService;
    private final CompanyService companyService;
    private final StudentDocumentService documentService;
    private final InterviewScheduleService interviewService;
    private final OfferService offerService;
    private final SystemSettingService settingService;
    private final AnnouncementService announcementService;
    private final InterviewExperienceService interviewExperienceService;
    private final CacheManager cacheManager;

    public AdminController(AdminService adminService,
                           PlacementDriveService driveService,
                           PlacementApplicationService applicationService,
                           CompanyService companyService,
                           StudentDocumentService documentService,
                           InterviewScheduleService interviewService,
                           OfferService offerService,
                           SystemSettingService settingService,
                           AnnouncementService announcementService,
                           InterviewExperienceService interviewExperienceService,
                           CacheManager cacheManager) {
        this.adminService = adminService;
        this.driveService = driveService;
        this.applicationService = applicationService;
        this.companyService = companyService;
        this.documentService = documentService;
        this.interviewService = interviewService;
        this.offerService = offerService;
        this.settingService = settingService;
        this.announcementService = announcementService;
        this.interviewExperienceService = interviewExperienceService;
        this.cacheManager = cacheManager;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get placement analytics dashboard statistics")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboardStats()));
    }

    @GetMapping("/students")
    @Operation(summary = "List, search, filter, and sort students")
    public ResponseEntity<ApiResponse<PagedResponse<StudentProfileResponse>>> getAllStudents(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String batch,
            @RequestParam(required = false) Boolean isPlaced,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        PagedResponse<StudentProfileResponse> paged = adminService.getAllStudents(
                department, batch, isPlaced, search, sortBy, sortDir, page, size);
        return ResponseEntity.ok(ApiResponse.paged("Students retrieved", paged));
    }

    @GetMapping("/students/{id}")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> getStudentById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getStudentById(id)));
    }

    @PutMapping("/students/{id}/eligibility")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> updateEligibility(
            @PathVariable Long id, @Valid @RequestBody UpdateEligibilityRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Eligibility updated", adminService.updateEligibility(id, request)));
    }

    @PutMapping("/students/{id}/placed")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> markStudentPlaced(
            @PathVariable Long id, @Valid @RequestBody MarkPlacedRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Student marked as placed", adminService.markStudentPlaced(id, request)));
    }

    @GetMapping("/documents")
    public ResponseEntity<ApiResponse<PagedResponse<StudentDocumentResponse>>> getDocuments(
            @RequestParam(required = false) VerificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.paged("Student documents",
                documentService.getDocumentsForAdmin(status, page, size)));
    }

    @PutMapping("/documents/{id}/verify")
    public ResponseEntity<ApiResponse<StudentDocumentResponse>> verifyDocument(
            @PathVariable Long id, @Valid @RequestBody VerifyDocumentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Document verification updated",
                documentService.verifyDocument(id, request, SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/drives")
    @Operation(summary = "List, search, and filter placement drives")
    public ResponseEntity<ApiResponse<PagedResponse<DriveResponse>>> getAllDrives(
            @RequestParam(required = false) DriveStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        PagedResponse<DriveResponse> paged = driveService.getAllDrives(page, size, status, search, sortBy, sortDir);
        return ResponseEntity.ok(ApiResponse.paged("Drives retrieved", paged));
    }

    @GetMapping("/drives/{id}")
    public ResponseEntity<ApiResponse<DriveResponse>> getDriveById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(driveService.getDriveById(id)));
    }

    @PostMapping("/drives")
    public ResponseEntity<ApiResponse<DriveResponse>> createDrive(@Valid @RequestBody CreateDriveRequest request) {
        DriveResponse created = driveService.createDrive(request, SecurityUtils.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Drive created", created));
    }

    @PutMapping("/drives/{id}")
    public ResponseEntity<ApiResponse<DriveResponse>> updateDrive(
            @PathVariable Long id, @Valid @RequestBody UpdateDriveRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Drive updated", driveService.updateDrive(id, request)));
    }

    @PutMapping("/drives/{id}/status")
    public ResponseEntity<ApiResponse<DriveResponse>> updateDriveStatus(
            @PathVariable Long id, @RequestParam DriveStatus status) {
        return ResponseEntity.ok(ApiResponse.ok("Drive status updated", driveService.updateDriveStatus(id, status)));
    }

    @DeleteMapping("/drives/{id}")
    public ResponseEntity<ApiResponse<MessageResponse>> deleteDrive(@PathVariable Long id) {
        driveService.deleteDrive(id);
        return ResponseEntity.ok(ApiResponse.ok("Drive cancelled successfully.",
                MessageResponse.ok("Drive cancelled successfully.")));
    }

    @GetMapping("/drives/{driveId}/applications")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationResponse>>> getDriveApplications(
            @PathVariable Long driveId,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PagedResponse<ApplicationResponse> paged = applicationService.getApplicationsByDrive(driveId, page, size, status);
        return ResponseEntity.ok(ApiResponse.paged("Drive applications", paged));
    }

    @GetMapping("/drives/{driveId}/applications/summary")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getApplicationStatusSummary(@PathVariable Long driveId) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getStatusSummaryForDrive(driveId)));
    }

    @PutMapping("/applications/{applicationId}/status")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateApplicationStatus(
            @PathVariable Long applicationId, @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Application status updated",
                applicationService.updateApplicationStatus(applicationId, request, SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/applications/{applicationId}/history")
    public ResponseEntity<ApiResponse<List<ApplicationStatusHistoryResponse>>> getApplicationHistory(
            @PathVariable Long applicationId) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.getApplicationHistory(applicationId, SecurityUtils.getCurrentUserId(), true)));
    }

    @PostMapping("/interviews")
    public ResponseEntity<ApiResponse<InterviewScheduleResponse>> scheduleInterview(
            @Valid @RequestBody InterviewScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Interview scheduled",
                        interviewService.scheduleInterview(request, SecurityUtils.getCurrentUserId())));
    }

    @PutMapping("/interviews/{id}")
    public ResponseEntity<ApiResponse<InterviewScheduleResponse>> updateInterview(
            @PathVariable Long id, @Valid @RequestBody UpdateInterviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Interview updated",
                interviewService.updateInterview(id, request, SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/drives/{driveId}/interviews")
    public ResponseEntity<ApiResponse<PagedResponse<InterviewScheduleResponse>>> getDriveInterviews(
            @PathVariable Long driveId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.paged("Drive interviews",
                interviewService.getInterviewsByDrive(driveId, page, size)));
    }

    @GetMapping("/offers")
    public ResponseEntity<ApiResponse<PagedResponse<OfferResponse>>> getAllOffers(
            @RequestParam(required = false) OfferStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.paged("Offers retrieved", offerService.getAllOffers(status, page, size)));
    }

    @PostMapping("/offers")
    public ResponseEntity<ApiResponse<OfferResponse>> createOffer(@Valid @RequestBody CreateOfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Offer issued", offerService.createOffer(request, SecurityUtils.getCurrentUserId())));
    }

    @PutMapping("/offers/{id}/revoke")
    public ResponseEntity<ApiResponse<OfferResponse>> revokeOffer(
            @PathVariable Long id, @RequestParam(required = false) String remarks) {
        return ResponseEntity.ok(ApiResponse.ok("Offer revoked",
                offerService.revokeOffer(id, remarks, SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/companies")
    public ResponseEntity<ApiResponse<PagedResponse<CompanyResponse>>> getAllCompanies(
            @RequestParam(required = false) VerificationStatus verificationStatus,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.paged("Companies retrieved",
                companyService.getCompanies(verificationStatus, search, page, size)));
    }

    @PostMapping("/companies")
    public ResponseEntity<ApiResponse<CompanyResponse>> createCompany(@Valid @RequestBody CreateCompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Company created", companyService.createCompany(request)));
    }

    @PutMapping("/companies/{id}")
    public ResponseEntity<ApiResponse<CompanyResponse>> updateCompany(
            @PathVariable Long id, @Valid @RequestBody UpdateCompanyRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company updated", companyService.updateCompany(id, request)));
    }

    @PutMapping("/companies/{id}/verify")
    public ResponseEntity<ApiResponse<CompanyResponse>> verifyCompany(
            @PathVariable Long id, @Valid @RequestBody VerifyCompanyRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company verification updated",
                companyService.verifyCompany(id, request, SecurityUtils.getCurrentUserId())));
    }

    @DeleteMapping("/companies/{id}")
    public ResponseEntity<ApiResponse<MessageResponse>> deleteCompany(@PathVariable Long id) {
        companyService.deleteCompany(id);
        return ResponseEntity.ok(ApiResponse.ok("Company deactivated successfully.",
                MessageResponse.ok("Company deactivated successfully.")));
    }

    @GetMapping("/announcements")
    public ResponseEntity<ApiResponse<PagedResponse<AnnouncementResponse>>> getAnnouncements(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.paged("Announcements",
                announcementService.getGlobalAnnouncements(page, size)));
    }

    @PostMapping("/announcements")
    public ResponseEntity<ApiResponse<AnnouncementResponse>> createAnnouncement(
            @Valid @RequestBody CreateAnnouncementRequest request) {
        AnnouncementResponse created = announcementService.createAnnouncement(
                request, SecurityUtils.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Announcement created", created));
    }

    @PutMapping("/announcements/{id}/toggle")
    public ResponseEntity<ApiResponse<AnnouncementResponse>> toggleAnnouncement(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Announcement toggled", announcementService.toggleActive(id)));
    }

    @DeleteMapping("/announcements/{id}")
    public ResponseEntity<ApiResponse<MessageResponse>> deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteAnnouncement(id);
        return ResponseEntity.ok(ApiResponse.ok("Announcement deleted.",
                MessageResponse.ok("Announcement deleted.")));
    }

    @GetMapping("/interview-experiences/pending")
    public ResponseEntity<ApiResponse<PagedResponse<InterviewExperienceResponse>>> getPendingExperiences(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.paged("Pending interview experiences",
                interviewExperienceService.getPending(page, size)));
    }

    @PutMapping("/interview-experiences/{id}/approve")
    public ResponseEntity<ApiResponse<InterviewExperienceResponse>> approveExperience(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Interview experience approved",
                interviewExperienceService.approve(id)));
    }

    @DeleteMapping("/interview-experiences/{id}")
    public ResponseEntity<ApiResponse<MessageResponse>> deleteExperience(@PathVariable Long id) {
        interviewExperienceService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Interview experience removed.",
                MessageResponse.ok("Interview experience removed.")));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> getSettings() {
        return ResponseEntity.ok(ApiResponse.ok(settingService.getAllSettings()));
    }

    @PutMapping("/settings/{key}")
    public ResponseEntity<ApiResponse<SystemSettingResponse>> updateSetting(
            @PathVariable String key, @Valid @RequestBody UpdateSystemSettingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Setting updated",
                settingService.updateSetting(key, request, SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/reports/students/excel")
    public void exportStudentsExcel(HttpServletResponse response) {
        adminService.exportStudentsToExcel(response);
    }

    @GetMapping("/reports/placement/pdf")
    public void exportPlacementPdf(HttpServletResponse response) {
        adminService.exportPlacementReportToPdf(response);
    }

    // ── Cache Management ───────────────────────────────────────────────

    @GetMapping("/cache/stats")
    @Operation(summary = "Inspect cache statistics")
    public ResponseEntity<ApiResponse<Map<String, Map<String, Object>>>> getCacheStats() {
        if (cacheManager instanceof BoundedLruCacheManager lru) {
            return ResponseEntity.ok(ApiResponse.ok(lru.getCacheStats()));
        }
        return ResponseEntity.ok(ApiResponse.ok(Map.of()));
    }

    @DeleteMapping("/cache")
    @Operation(summary = "Evict all cached entries")
    public ResponseEntity<ApiResponse<MessageResponse>> clearCaches() {
        if (cacheManager instanceof BoundedLruCacheManager lru) {
            lru.evictAllCaches();
        }
        return ResponseEntity.ok(ApiResponse.ok("All caches cleared.", MessageResponse.ok("All caches cleared.")));
    }
}
