package com.placement.tracker.repository;

import com.placement.tracker.entity.InterviewExperience;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InterviewExperienceRepository extends JpaRepository<InterviewExperience, Long> {
    Page<InterviewExperience> findByIsApproved(Boolean isApproved, Pageable pageable);
    Page<InterviewExperience> findByCompanyId(Long companyId, Pageable pageable);
    Page<InterviewExperience> findByStudentId(Long studentId, Pageable pageable);
}
