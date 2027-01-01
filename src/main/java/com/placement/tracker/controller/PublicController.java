package com.placement.tracker.controller;

import com.placement.tracker.dto.response.ApiResponse;
import com.placement.tracker.dto.response.CompanyResponse;
import com.placement.tracker.dto.response.DriveResponse;
import com.placement.tracker.dto.response.InterviewExperienceResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.service.CompanyService;
import com.placement.tracker.service.InterviewExperienceService;
import com.placement.tracker.service.PlacementDriveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@Tag(name = "Public", description = "Publicly accessible companies, upcoming drives, and approved interview experiences")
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
    @Operation(summary = "List all active companies")
    public ResponseEntity<ApiResponse<List<CompanyResponse>>> getAllCompanies() {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getAllCompanies()));
    }

    @GetMapping("/companies/{id}")
    @Operation(summary = "Get company details by ID")
    public ResponseEntity<ApiResponse<CompanyResponse>> getCompanyById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getCompanyById(id)));
    }

    @GetMapping("/drives/upcoming")
    @Operation(summary = "List upcoming and open placement drives")
    public ResponseEntity<ApiResponse<List<DriveResponse>>> getUpcomingDrives() {
        return ResponseEntity.ok(ApiResponse.ok(driveService.getUpcomingDrives()));
    }

    @GetMapping("/interview-experiences")
    @Operation(summary = "List approved interview experiences")
    public ResponseEntity<ApiResponse<PagedResponse<InterviewExperienceResponse>>> getApprovedExperiences(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        PagedResponse<InterviewExperienceResponse> paged = interviewExperienceService.getApproved(page, size);
        return ResponseEntity.ok(ApiResponse.paged("Approved interview experiences", paged));
    }

    @GetMapping("/interview-experiences/company/{companyId}")
    @Operation(summary = "List approved interview experiences for a specific company")
    public ResponseEntity<ApiResponse<PagedResponse<InterviewExperienceResponse>>> getExperiencesByCompany(
            @PathVariable Long companyId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        PagedResponse<InterviewExperienceResponse> paged = interviewExperienceService.getByCompany(companyId, page, size);
        return ResponseEntity.ok(ApiResponse.paged("Company interview experiences", paged));
    }

    @PutMapping("/interview-experiences/{id}/upvote")
    @Operation(summary = "Upvote an interview experience")
    public ResponseEntity<ApiResponse<InterviewExperienceResponse>> upvote(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Upvoted", interviewExperienceService.upvote(id)));
    }
}
