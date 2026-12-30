package com.placement.tracker.repository;

import com.placement.tracker.entity.Offer;
import com.placement.tracker.enums.OfferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OfferRepository extends JpaRepository<Offer, Long> {
    @EntityGraph(attributePaths = {"student", "student.user", "drive", "drive.company"})
    List<Offer> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    Optional<Offer> findByApplicationId(Long applicationId);

    @EntityGraph(attributePaths = {"student", "student.user", "drive", "drive.company"})
    Page<Offer> findByStatus(OfferStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "student.user", "drive", "drive.company"})
    Page<Offer> findAll(Pageable pageable);

    long countByStudentIdAndStatus(Long studentId, OfferStatus status);
}
