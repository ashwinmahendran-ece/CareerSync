package com.placement.tracker.service.impl;

import com.placement.tracker.request.CreateDriveRequest;
import com.placement.tracker.request.UpdateDriveRequest;
import com.placement.tracker.dto.response.DriveResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.Company;
import com.placement.tracker.entity.PlacementDrive;
import com.placement.tracker.entity.Student;
import com.placement.tracker.entity.User;
import com.placement.tracker.enums.DriveStatus;
import com.placement.tracker.exception.BadRequestException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.*;
import com.placement.tracker.service.NotificationService;
import com.placement.tracker.service.PlacementDriveService;
import com.placement.tracker.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class PlacementDriveServiceImpl implements PlacementDriveService {

    private final PlacementDriveRepository driveRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final NotificationService notificationService;
    private final SystemSettingService settingService;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<DriveResponse> getAllDrives(int page, int size, DriveStatus status,
                                                     String search, String sortBy, String sortDir) {
        String safeSort = switch (sortBy == null ? "" : sortBy) {
            case "ctcOffered", "registrationDeadline", "driveDate", "jobRole", "createdAt" -> sortBy;
            default -> "createdAt";
        };
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(safeSort).ascending() : Sort.by(safeSort).descending();
        String s = (search == null || search.isBlank()) ? null : search.trim();
        Page<PlacementDrive> result = driveRepository.findWithFilters(status, s, PageRequest.of(page, size, sort));
        Map<Long, Long> appCounts = loadApplicationCounts(result.getContent());
        return PagedResponse.from(result.map(d -> toResponse(d, appCounts.getOrDefault(d.getId(), 0L))));
    }

    @Override
    @Transactional(readOnly = true)
    public DriveResponse getDriveById(Long id) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive", id));
        return toResponse(drive, driveRepository.countApplicationsByDriveId(id));
    }

    @Override
    @Transactional(readOnly = true)
    public DriveResponse getDriveById(Long id, Long studentUserId) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive", id));
        DriveResponse response = toResponse(drive, driveRepository.countApplicationsByDriveId(id));

        if (studentUserId != null) {
            Student student = studentRepository.findByUserId(studentUserId).orElse(null);
            if (student != null) {
                response.setAlreadyApplied(
                        applicationRepository.existsByStudentIdAndDriveId(student.getId(), drive.getId()));
            }
        }
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DriveResponse> getEligibleDrivesForStudent(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));

        if (Boolean.FALSE.equals(student.getIsPlacementEligible())) {
            return List.of();
        }
        boolean allowDream = settingService.getBooleanValue("ALLOW_DREAM_OFFER_AFTER_PLACEMENT", true);
        double dreamMultiplier = settingService.getDoubleValue("DREAM_OFFER_MIN_MULTIPLIER", 1.5);
        if (Boolean.TRUE.equals(student.getIsPlaced()) && !allowDream) {
            return List.of();
        }

        Double cgpa = student.getCgpa() == null ? 0.0 : student.getCgpa();
        Integer backlogs = student.getBacklogs() == null ? 0 : student.getBacklogs();

        List<PlacementDrive> eligible = driveRepository.findEligibleDrivesForStudent(
                cgpa, backlogs, student.getDepartment(), LocalDate.now());

        List<PlacementDrive> filtered = eligible.stream()
                .filter(d -> matchesDepartmentAndBatch(d, student))
                .filter(d -> !Boolean.TRUE.equals(student.getIsPlaced())
                        || (student.getPlacedCtc() != null && d.getCtcOffered() != null
                            && d.getCtcOffered() >= student.getPlacedCtc() * dreamMultiplier))
                .filter(d -> !applicationRepository.existsByStudentIdAndDriveId(student.getId(), d.getId()))
                .toList();
        Map<Long, Long> appCounts = loadApplicationCounts(filtered);
        return filtered.stream()
                .map(d -> toResponse(d, appCounts.getOrDefault(d.getId(), 0L)))
                .toList();
    }

    @Override
    @CacheEvict(value = {"upcomingDrives", "adminDashboard"}, allEntries = true)
    public DriveResponse createDrive(CreateDriveRequest request, Long adminUserId) {
        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company", request.getCompanyId()));

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        if (request.getRegistrationDeadline().isAfter(request.getDriveDate())) {
            throw new BadRequestException("Registration deadline must be before the drive date.");
        }

        PlacementDrive drive = PlacementDrive.builder()
                .company(company)
                .jobRole(request.getJobRole())
                .jobDescription(request.getJobDescription())
                .jobType(request.getJobType())
                .location(request.getLocation())
                .ctcOffered(request.getCtcOffered())
                .stipend(request.getStipend())
                .minCgpa(request.getMinCgpa())
                .maxBacklogs(request.getMaxBacklogs() == null ? 0 : request.getMaxBacklogs())
                .eligibleDepartments(request.getEligibleDepartments())
                .eligibleBatches(request.getEligibleBatches())
                .eligibleCourses(request.getEligibleCourses())
                .eligibleGraduationYears(request.getEligibleGraduationYears())
                .requiredDocuments(request.getRequiredDocuments())
                .applicationStartDate(request.getApplicationStartDate())
                .registrationDeadline(request.getRegistrationDeadline())
                .driveDate(request.getDriveDate())
                .skillsRequired(request.getSkillsRequired())
                .bondDetails(request.getBondDetails())
                .serviceAgreementMonths(request.getServiceAgreementMonths())
                .roundsInfo(request.getRoundsInfo())
                .maxApplications(request.getMaxApplications())
                .status(DriveStatus.REGISTRATION_OPEN)
                .createdBy(admin)
                .build();

        drive = driveRepository.save(drive);

        notificationService.broadcastToDepartment(
                request.getEligibleDepartments(),
                "New Drive: " + company.getName(),
                "A new opening for " + request.getJobRole() + " at " + company.getName()
                        + " is open. Apply before " + request.getRegistrationDeadline() + ".",
                "DRIVE_ALERT");

        return toResponse(drive, 0L);
    }

    @Override
    @CacheEvict(value = {"upcomingDrives", "adminDashboard"}, allEntries = true)
    public DriveResponse updateDrive(Long id, UpdateDriveRequest request) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive", id));

        if (request.getJobRole() != null) drive.setJobRole(request.getJobRole());
        if (request.getJobDescription() != null) drive.setJobDescription(request.getJobDescription());
        if (request.getJobType() != null) drive.setJobType(request.getJobType());
        if (request.getLocation() != null) drive.setLocation(request.getLocation());
        if (request.getCtcOffered() != null) drive.setCtcOffered(request.getCtcOffered());
        if (request.getStipend() != null) drive.setStipend(request.getStipend());
        if (request.getMinCgpa() != null) drive.setMinCgpa(request.getMinCgpa());
        if (request.getMaxBacklogs() != null) drive.setMaxBacklogs(request.getMaxBacklogs());
        if (request.getEligibleDepartments() != null) drive.setEligibleDepartments(request.getEligibleDepartments());
        if (request.getEligibleBatches() != null) drive.setEligibleBatches(request.getEligibleBatches());
        if (request.getEligibleCourses() != null) drive.setEligibleCourses(request.getEligibleCourses());
        if (request.getEligibleGraduationYears() != null) drive.setEligibleGraduationYears(request.getEligibleGraduationYears());
        if (request.getRequiredDocuments() != null) drive.setRequiredDocuments(request.getRequiredDocuments());
        if (request.getApplicationStartDate() != null) drive.setApplicationStartDate(request.getApplicationStartDate());
        if (request.getRegistrationDeadline() != null) drive.setRegistrationDeadline(request.getRegistrationDeadline());
        if (request.getDriveDate() != null) drive.setDriveDate(request.getDriveDate());
        if (request.getSkillsRequired() != null) drive.setSkillsRequired(request.getSkillsRequired());
        if (request.getBondDetails() != null) drive.setBondDetails(request.getBondDetails());
        if (request.getServiceAgreementMonths() != null) drive.setServiceAgreementMonths(request.getServiceAgreementMonths());
        if (request.getRoundsInfo() != null) drive.setRoundsInfo(request.getRoundsInfo());
        if (request.getMaxApplications() != null) drive.setMaxApplications(request.getMaxApplications());
        if (request.getStatus() != null) drive.setStatus(request.getStatus());

        return toResponse(driveRepository.save(drive), driveRepository.countApplicationsByDriveId(id));
    }

    @Override
    @CacheEvict(value = {"upcomingDrives", "adminDashboard"}, allEntries = true)
    public void deleteDrive(Long id) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive", id));
        drive.setStatus(DriveStatus.CANCELLED);
        drive.setIsDeleted(true);
        drive.setDeletedAt(LocalDateTime.now());
        driveRepository.save(drive);
    }

    @Override
    @CacheEvict(value = {"upcomingDrives", "adminDashboard"}, allEntries = true)
    public DriveResponse updateDriveStatus(Long id, DriveStatus status) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive", id));
        drive.setStatus(status);
        return toResponse(driveRepository.save(drive), driveRepository.countApplicationsByDriveId(id));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable("upcomingDrives")
    public List<DriveResponse> getUpcomingDrives() {
        List<PlacementDrive> upcoming = driveRepository.findUpcomingDrives(LocalDate.now());
        Map<Long, Long> appCounts = loadApplicationCounts(upcoming);
        return upcoming.stream()
                .map(d -> toResponse(d, appCounts.getOrDefault(d.getId(), 0L)))
                .toList();
    }

    private Map<Long, Long> loadApplicationCounts(List<PlacementDrive> drives) {
        if (drives == null || drives.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = drives.stream().map(PlacementDrive::getId).toList();
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : driveRepository.countApplicationsGroupedByDriveIds(ids)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    private boolean matchesDepartmentAndBatch(PlacementDrive drive, Student student) {
        boolean deptOk = drive.getEligibleDepartments() == null
                || drive.getEligibleDepartments().isBlank()
                || drive.getEligibleDepartments().equalsIgnoreCase("ALL")
                || Arrays.stream(drive.getEligibleDepartments().split(","))
                        .map(String::trim)
                        .anyMatch(d -> d.equalsIgnoreCase(student.getDepartment()));

        boolean batchOk = drive.getEligibleBatches() == null
                || drive.getEligibleBatches().isBlank()
                || Arrays.stream(drive.getEligibleBatches().split(","))
                        .map(String::trim)
                        .anyMatch(b -> b.equalsIgnoreCase(student.getBatch()));

        return deptOk && batchOk;
    }

    private DriveResponse toResponse(PlacementDrive d, long totalApplications) {
        return DriveResponse.builder()
                .id(d.getId())
                .companyId(d.getCompany().getId())
                .companyName(d.getCompany().getName())
                .companyLogoUrl(d.getCompany().getLogoUrl())
                .companyIndustry(d.getCompany().getIndustry())
                .jobRole(d.getJobRole())
                .jobDescription(d.getJobDescription())
                .jobType(d.getJobType())
                .location(d.getLocation())
                .ctcOffered(d.getCtcOffered())
                .stipend(d.getStipend())
                .minCgpa(d.getMinCgpa())
                .maxBacklogs(d.getMaxBacklogs())
                .eligibleDepartments(d.getEligibleDepartments())
                .eligibleBatches(d.getEligibleBatches())
                .eligibleCourses(d.getEligibleCourses())
                .eligibleGraduationYears(d.getEligibleGraduationYears())
                .requiredDocuments(d.getRequiredDocuments())
                .applicationStartDate(d.getApplicationStartDate())
                .registrationDeadline(d.getRegistrationDeadline())
                .driveDate(d.getDriveDate())
                .skillsRequired(d.getSkillsRequired())
                .bondDetails(d.getBondDetails())
                .serviceAgreementMonths(d.getServiceAgreementMonths())
                .status(d.getStatus())
                .roundsInfo(d.getRoundsInfo())
                .maxApplications(d.getMaxApplications())
                .totalApplications(totalApplications)
                .createdAt(d.getCreatedAt())
                .build();
    }
}
