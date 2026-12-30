package com.placement.tracker.service.impl;

import com.placement.tracker.request.UpdateStudentProfileRequest;
import com.placement.tracker.dto.response.ApplicationResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.dto.response.StudentDashboardResponse;
import com.placement.tracker.dto.response.StudentDocumentResponse;
import com.placement.tracker.dto.response.StudentProfileResponse;
import com.placement.tracker.entity.Student;
import com.placement.tracker.enums.DocumentType;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.PlacementApplicationRepository;
import com.placement.tracker.repository.PlacementDriveRepository;
import com.placement.tracker.repository.StudentRepository;
import com.placement.tracker.service.PlacementApplicationService;
import com.placement.tracker.service.StudentDocumentService;
import com.placement.tracker.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final PlacementDriveRepository driveRepository;
    private final PlacementApplicationService applicationService;
    private final StudentDocumentService studentDocumentService;

    @Override
    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));
        return toResponse(student);
    }

    @Override
    public StudentProfileResponse updateProfile(Long userId, UpdateStudentProfileRequest request) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));

        if (request.getName() != null) student.getUser().setName(request.getName());
        if (request.getCourse() != null) student.setCourse(request.getCourse());
        if (request.getGraduationYear() != null) student.setGraduationYear(request.getGraduationYear());
        if (request.getPhoneNumber() != null) student.setPhoneNumber(request.getPhoneNumber());
        if (request.getDateOfBirth() != null) student.setDateOfBirth(request.getDateOfBirth());
        if (request.getGender() != null) student.setGender(request.getGender());
        if (request.getAddress() != null) student.setAddress(request.getAddress());
        if (request.getCgpa() != null) student.setCgpa(request.getCgpa());
        if (request.getBacklogs() != null) student.setBacklogs(request.getBacklogs());
        if (request.getSemester() != null) student.setSemester(request.getSemester());
        if (request.getSkills() != null) student.setSkills(request.getSkills());
        if (request.getLinkedinUrl() != null) student.setLinkedinUrl(request.getLinkedinUrl());
        if (request.getGithubUrl() != null) student.setGithubUrl(request.getGithubUrl());
        if (request.getPortfolioUrl() != null) student.setPortfolioUrl(request.getPortfolioUrl());

        return toResponse(studentRepository.save(student));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDashboardResponse getDashboardStats(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));

        long totalApplied = applicationRepository.findByStudentId(student.getId(), PageRequest.of(0, 1))
                .getTotalElements();
        long shortlisted = applicationRepository.countShortlistedForStudent(student.getId());
        long offers = applicationRepository.countOffersForStudent(student.getId());
        long rejected = applicationRepository.countRejectedForStudent(student.getId());

        Double cgpa = student.getCgpa() == null ? 0.0 : student.getCgpa();
        Integer backlogs = student.getBacklogs() == null ? 0 : student.getBacklogs();
        long eligibleDrives = Boolean.TRUE.equals(student.getIsPlacementEligible())
                ? driveRepository.findEligibleDrivesForStudent(cgpa, backlogs, student.getDepartment(), LocalDate.now()).size()
                : 0;

        return StudentDashboardResponse.builder()
                .totalApplied(totalApplied)
                .shortlisted(shortlisted)
                .offersReceived(offers)
                .rejected(rejected)
                .eligibleDrives(eligibleDrives)
                .isPlaced(Boolean.TRUE.equals(student.getIsPlaced()))
                .placedCompany(student.getPlacedCompany())
                .placedCtc(student.getPlacedCtc())
                .build();
    }

    @Override
    public String uploadResume(Long userId, MultipartFile file) {
        StudentDocumentResponse doc = studentDocumentService.uploadDocument(userId, DocumentType.RESUME, "Resume", file);
        return "/api/documents/" + doc.getId() + "/download";
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> getMyApplications(Long userId, int page, int size) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));
        return applicationService.getApplicationsByStudent(student.getId(), page, size);
    }

    @Override
    public ApplicationResponse applyToDrive(Long userId, Long driveId) {
        return applicationService.applyToDrive(userId, driveId);
    }

    @Override
    public void withdrawApplication(Long userId, Long applicationId) {
        applicationService.withdrawApplication(userId, applicationId);
    }

    private StudentProfileResponse toResponse(Student s) {
        return StudentProfileResponse.builder()
                .id(s.getId())
                .userId(s.getUser().getId())
                .name(s.getUser().getName())
                .email(s.getUser().getEmail())
                .rollNumber(s.getRollNumber())
                .department(s.getDepartment())
                .course(s.getCourse())
                .graduationYear(s.getGraduationYear())
                .batch(s.getBatch())
                .semester(s.getSemester())
                .cgpa(s.getCgpa())
                .tenthPercentage(s.getTenthPercentage())
                .twelfthPercentage(s.getTwelfthPercentage())
                .backlogs(s.getBacklogs())
                .phoneNumber(s.getPhoneNumber())
                .dateOfBirth(s.getDateOfBirth())
                .gender(s.getGender())
                .address(s.getAddress())
                .linkedinUrl(s.getLinkedinUrl())
                .githubUrl(s.getGithubUrl())
                .portfolioUrl(s.getPortfolioUrl())
                .resumeUrl(s.getResumeUrl())
                .skills(s.getSkills())
                .isPlacementEligible(s.getIsPlacementEligible())
                .isPlaced(s.getIsPlaced())
                .placedCompany(s.getPlacedCompany())
                .placedCtc(s.getPlacedCtc())
                .placedDate(s.getPlacedDate())
                .profilePicture(s.getUser().getProfilePicture())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
