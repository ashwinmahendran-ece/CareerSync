package com.placement.tracker.controller;

import com.placement.tracker.dto.response.ApiResponse;
import com.placement.tracker.dto.response.CompanyResponse;
import com.placement.tracker.dto.response.DriveResponse;
import com.placement.tracker.dto.response.InterviewExperienceResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.service.CompanyService;
import com.placement.tracker.service.InterviewExperienceService;
import com.placement.tracker.service.PlacementDriveService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class PublicController {

    private final CompanyService companyService;
    private final PlacementDriveService driveService;
    private final InterviewExperienceService interviewExperienceService;

    public PublicController(CompanyService companyService,
                            PlacementDriveService driveService,
                            InterviewExperienceService interviewExperienceService) {
        this.companyService = companyService;
        this.driveService = driveService;
        this.interviewExperienceService = interviewExperienceService;
    }

    @GetMapping("/companies")
    public ResponseEntity<ApiResponse<List<CompanyResponse>>> getAllCompanies() {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getAllCompanies()));
    }

    @GetMapping("/companies/{id}")
    public ResponseEntity<ApiResponse<CompanyResponse>> getCompanyById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getCompanyById(id)));
    }

    @GetMapping("/drives/upcoming")
    public ResponseEntity<ApiResponse<List<DriveResponse>>> getUpcomingDrives() {
        return ResponseEntity.ok(ApiResponse.ok(driveService.getUpcomingDrives()));
    }

    @GetMapping("/interview-experiences")
    public ResponseEntity<ApiResponse<PagedResponse<InterviewExperienceResponse>>> getApprovedExperiences(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<InterviewExperienceResponse> paged = interviewExperienceService.getApproved(page, size);
        return ResponseEntity.ok(ApiResponse.paged("Approved interview experiences", paged));
    }

    @GetMapping("/interview-experiences/company/{companyId}")
    public ResponseEntity<ApiResponse<PagedResponse<InterviewExperienceResponse>>> getExperiencesByCompany(
            @PathVariable Long companyId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<InterviewExperienceResponse> paged = interviewExperienceService.getByCompany(companyId, page, size);
        return ResponseEntity.ok(ApiResponse.paged("Company interview experiences", paged));
    }

    @PutMapping("/interview-experiences/{id}/upvote")
    public ResponseEntity<ApiResponse<InterviewExperienceResponse>> upvote(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Upvoted", interviewExperienceService.upvote(id)));
    }
}
