package com.placement.tracker.repository;

import com.placement.tracker.entity.Student;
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
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByRollNumber(String rollNumber);

    Page<Student> findByDepartment(String department, Pageable pageable);
    Page<Student> findByBatch(String batch, Pageable pageable);

    @Query("SELECT s FROM Student s WHERE s.isPlacementEligible = true AND s.isPlaced = false")
    List<Student> findUnplacedEligibleStudents();

    @Query("SELECT s FROM Student s WHERE s.cgpa >= :minCgpa AND s.backlogs <= :maxBacklogs AND s.isPlacementEligible = true")
    List<Student> findEligibleForDrive(@Param("minCgpa") Double minCgpa, @Param("maxBacklogs") Integer maxBacklogs);

    @Query("SELECT COUNT(s) FROM Student s WHERE s.isPlaced = true")
    long countPlacedStudents();

    @Query("SELECT COUNT(s) FROM Student s WHERE s.isPlaced = false AND s.isPlacementEligible = true")
    long countUnplacedEligibleStudents();

    @Query("SELECT s.department, COUNT(s) FROM Student s WHERE s.isPlaced = true GROUP BY s.department")
    List<Object[]> countPlacedByDepartment();

    @EntityGraph(attributePaths = {"user"})
    @Query("SELECT s FROM Student s WHERE s.isDeleted = false AND " +
           "(:department IS NULL OR s.department = :department) AND " +
           "(:batch IS NULL OR s.batch = :batch) AND " +
           "(:isPlaced IS NULL OR s.isPlaced = :isPlaced) AND " +
           "(:search IS NULL OR LOWER(s.rollNumber) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(s.user.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(s.user.email) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Student> findWithFilters(@Param("department") String department,
                                   @Param("batch") String batch,
                                   @Param("isPlaced") Boolean isPlaced,
                                   @Param("search") String search,
                                   Pageable pageable);

    @Query("SELECT AVG(s.cgpa) FROM Student s WHERE s.department = :department")
    Double avgCgpaByDepartment(@Param("department") String department);

    @Query("SELECT AVG(s.placedCtc) FROM Student s WHERE s.isPlaced = true AND s.placedCtc IS NOT NULL")
    Double findAveragePlacedCtc();

    @Query("SELECT MAX(s.placedCtc) FROM Student s WHERE s.isPlaced = true AND s.placedCtc IS NOT NULL")
    Double findMaxPlacedCtc();
}
