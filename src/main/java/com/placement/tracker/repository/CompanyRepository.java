package com.placement.tracker.repository;

import com.placement.tracker.entity.Company;
import com.placement.tracker.enums.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {
    Page<Company> findByIsActive(Boolean isActive, Pageable pageable);
    boolean existsByName(String name);

    @Query("SELECT c FROM Company c WHERE c.isDeleted = false ORDER BY c.name ASC")
    List<Company> findAllNotDeleted();

    @Query("SELECT d.company.id, COUNT(d) FROM PlacementDrive d WHERE d.isDeleted = false GROUP BY d.company.id")
    List<Object[]> countDrivesGroupedByCompany();

    @Query("SELECT c FROM Company c WHERE c.isDeleted = false AND " +
           "(:verificationStatus IS NULL OR c.verificationStatus = :verificationStatus) AND " +
           "(:search IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(c.industry) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Company> findWithFilters(@Param("verificationStatus") VerificationStatus verificationStatus,
                                  @Param("search") String search,
                                  Pageable pageable);
}
