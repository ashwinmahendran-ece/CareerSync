package com.placement.tracker.repository;

import com.placement.tracker.entity.InterviewSchedule;
import com.placement.tracker.enums.InterviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InterviewScheduleRepository extends JpaRepository<InterviewSchedule, Long> {
    @EntityGraph(attributePaths = {"application", "application.student", "application.student.user", "application.drive", "application.drive.company"})
    List<InterviewSchedule> findByApplicationIdOrderByRoundNumberAsc(Long applicationId);

    @EntityGraph(attributePaths = {"application", "application.student", "application.student.user", "application.drive", "application.drive.company"})
    @Query("SELECT i FROM InterviewSchedule i WHERE i.application.student.id = :studentId ORDER BY i.scheduledAt ASC")
    List<InterviewSchedule> findByStudentId(@Param("studentId") Long studentId);

    @EntityGraph(attributePaths = {"application", "application.student", "application.student.user", "application.drive", "application.drive.company"})
    @Query("SELECT i FROM InterviewSchedule i WHERE i.application.drive.id = :driveId ORDER BY i.scheduledAt ASC")
    Page<InterviewSchedule> findByDriveId(@Param("driveId") Long driveId, Pageable pageable);

    Page<InterviewSchedule> findByStatus(InterviewStatus status, Pageable pageable);
}
