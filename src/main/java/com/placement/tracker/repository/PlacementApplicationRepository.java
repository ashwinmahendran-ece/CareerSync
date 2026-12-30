package com.placement.tracker.repository;

import com.placement.tracker.entity.PlacementApplication;
import com.placement.tracker.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlacementApplicationRepository extends JpaRepository<PlacementApplication, Long> {

    Optional<PlacementApplication> findByStudentIdAndDriveId(Long studentId, Long driveId);
    boolean existsByStudentIdAndDriveId(Long studentId, Long driveId);

    @EntityGraph(attributePaths = {"student", "student.user", "drive", "drive.company"})
    Page<PlacementApplication> findByStudentId(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "student.user", "drive", "drive.company"})
    Page<PlacementApplication> findByDriveId(Long driveId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "student.user", "drive", "drive.company"})
    Page<PlacementApplication> findByDriveIdAndStatus(Long driveId, ApplicationStatus status, Pageable pageable);

    List<PlacementApplication> findByDriveIdAndStatus(Long driveId, ApplicationStatus status);

    @Query("SELECT a.status, COUNT(a) FROM PlacementApplication a WHERE a.drive.id = :driveId GROUP BY a.status")
    List<Object[]> countByStatusForDrive(@Param("driveId") Long driveId);

    @Query("SELECT a.status, COUNT(a) FROM PlacementApplication a GROUP BY a.status")
    List<Object[]> countAllByStatus();

    @Query("SELECT COUNT(a) FROM PlacementApplication a WHERE a.student.id = :studentId AND a.status = 'OFFER_RECEIVED'")
    long countOffersForStudent(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(a) FROM PlacementApplication a WHERE a.student.id = :studentId AND a.status = 'SHORTLISTED'")
    long countShortlistedForStudent(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(a) FROM PlacementApplication a WHERE a.student.id = :studentId AND a.status = 'REJECTED'")
    long countRejectedForStudent(@Param("studentId") Long studentId);

    @Query("SELECT a FROM PlacementApplication a WHERE a.student.id = :studentId AND a.status NOT IN ('REJECTED','WITHDRAWN')")
    List<PlacementApplication> findActiveApplicationsByStudent(@Param("studentId") Long studentId);
}
