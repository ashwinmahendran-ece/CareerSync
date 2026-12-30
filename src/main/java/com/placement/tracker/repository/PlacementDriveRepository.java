package com.placement.tracker.repository;

import com.placement.tracker.entity.PlacementDrive;
import com.placement.tracker.enums.DriveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PlacementDriveRepository extends JpaRepository<PlacementDrive, Long> {

    @EntityGraph(attributePaths = {"company"})
    Optional<PlacementDrive> findById(Long id);

    @EntityGraph(attributePaths = {"company"})
    Page<PlacementDrive> findByStatus(DriveStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"company"})
    @Query("SELECT d FROM PlacementDrive d WHERE d.isDeleted = false AND " +
           "(:status IS NULL OR d.status = :status) AND " +
           "(:search IS NULL OR LOWER(d.jobRole) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(d.company.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(d.location) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<PlacementDrive> findWithFilters(@Param("status") DriveStatus status,
                                         @Param("search") String search,
                                         Pageable pageable);

    @EntityGraph(attributePaths = {"company"})
    @Query("SELECT d FROM PlacementDrive d WHERE d.isDeleted = false AND d.registrationDeadline >= :today AND d.status IN ('UPCOMING','REGISTRATION_OPEN','PUBLISHED')")
    List<PlacementDrive> findUpcomingDrives(@Param("today") LocalDate today);

    @Query("SELECT d FROM PlacementDrive d WHERE d.company.id = :companyId AND d.isDeleted = false")
    List<PlacementDrive> findByCompanyId(@Param("companyId") Long companyId);

    @EntityGraph(attributePaths = {"company"})
    @Query("SELECT d FROM PlacementDrive d WHERE d.isDeleted = false AND " +
           "(d.minCgpa IS NULL OR d.minCgpa <= :cgpa) AND " +
           "(d.maxBacklogs IS NULL OR d.maxBacklogs >= :backlogs) AND " +
           "d.status IN ('REGISTRATION_OPEN', 'PUBLISHED') AND " +
           "(d.applicationStartDate IS NULL OR d.applicationStartDate <= :today) AND " +
           "(d.registrationDeadline IS NULL OR d.registrationDeadline >= :today) AND " +
           "(d.eligibleDepartments IS NULL OR d.eligibleDepartments = '' OR UPPER(d.eligibleDepartments) = 'ALL' OR d.eligibleDepartments LIKE %:department%)")
    List<PlacementDrive> findEligibleDrivesForStudent(@Param("cgpa") Double cgpa,
                                                       @Param("backlogs") Integer backlogs,
                                                       @Param("department") String department,
                                                       @Param("today") LocalDate today);

    @Query("SELECT COUNT(a) FROM PlacementApplication a WHERE a.drive.id = :driveId")
    long countApplicationsByDriveId(@Param("driveId") Long driveId);

    @Query("SELECT a.drive.id, COUNT(a) FROM PlacementApplication a WHERE a.drive.id IN :driveIds GROUP BY a.drive.id")
    List<Object[]> countApplicationsGroupedByDriveIds(@Param("driveIds") List<Long> driveIds);
}
