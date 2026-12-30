package com.placement.tracker.service.impl;

import com.placement.tracker.request.CreateInterviewExperienceRequest;
import com.placement.tracker.dto.response.InterviewExperienceResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.Company;
import com.placement.tracker.entity.InterviewExperience;
import com.placement.tracker.entity.Student;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.CompanyRepository;
import com.placement.tracker.repository.InterviewExperienceRepository;
import com.placement.tracker.repository.StudentRepository;
import com.placement.tracker.service.InterviewExperienceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class InterviewExperienceServiceImpl implements InterviewExperienceService {

    private final InterviewExperienceRepository experienceRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;

    @Override
    public InterviewExperienceResponse submit(Long studentUserId, CreateInterviewExperienceRequest request) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));

        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company", request.getCompanyId()));

        InterviewExperience experience = InterviewExperience.builder()
                .student(student)
                .company(company)
                .jobRole(request.getJobRole())
                .experienceYear(request.getExperienceYear())
                .content(request.getContent())
                .difficultyLevel(request.getDifficultyLevel())
                .outcome(request.getOutcome())
                .isApproved(false) // requires admin moderation before becoming publicly visible
                .build();

        return toResponse(experienceRepository.save(experience));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InterviewExperienceResponse> getApproved(int page, int size) {
        Page<InterviewExperience> result = experienceRepository.findByIsApproved(
                true, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InterviewExperienceResponse> getPending(int page, int size) {
        Page<InterviewExperience> result = experienceRepository.findByIsApproved(
                false, PageRequest.of(page, size, Sort.by("createdAt").ascending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InterviewExperienceResponse> getByCompany(Long companyId, int page, int size) {
        Page<InterviewExperience> result = experienceRepository.findByCompanyId(
                companyId, PageRequest.of(page, size, Sort.by("upvotes").descending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InterviewExperienceResponse> getByStudent(Long studentId, int page, int size) {
        Page<InterviewExperience> result = experienceRepository.findByStudentId(
                studentId, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    public InterviewExperienceResponse approve(Long id) {
        InterviewExperience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview experience", id));
        experience.setIsApproved(true);
        return toResponse(experienceRepository.save(experience));
    }

    @Override
    public void delete(Long id) {
        InterviewExperience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview experience", id));
        experienceRepository.delete(experience);
    }

    @Override
    public InterviewExperienceResponse upvote(Long id) {
        InterviewExperience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview experience", id));
        experience.setUpvotes((experience.getUpvotes() == null ? 0 : experience.getUpvotes()) + 1);
        return toResponse(experienceRepository.save(experience));
    }

    private InterviewExperienceResponse toResponse(InterviewExperience e) {
        return InterviewExperienceResponse.builder()
                .id(e.getId())
                .studentId(e.getStudent().getId())
                .studentName(e.getStudent().getUser().getName())
                .department(e.getStudent().getDepartment())
                .companyId(e.getCompany().getId())
                .companyName(e.getCompany().getName())
                .jobRole(e.getJobRole())
                .experienceYear(e.getExperienceYear())
                .content(e.getContent())
                .difficultyLevel(e.getDifficultyLevel())
                .outcome(e.getOutcome())
                .isApproved(e.getIsApproved())
                .upvotes(e.getUpvotes())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
