package com.placement.tracker.repository;

import com.placement.tracker.entity.StudentDocument;
import com.placement.tracker.enums.DocumentType;
import com.placement.tracker.enums.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {
    @EntityGraph(attributePaths = {"student", "student.user"})
    List<StudentDocument> findByStudentIdOrderByUploadedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "student.user"})
    Page<StudentDocument> findByVerificationStatus(VerificationStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "student.user"})
    Page<StudentDocument> findAll(Pageable pageable);

    boolean existsByStudentIdAndDocumentTypeAndVerificationStatus(
            Long studentId, DocumentType documentType, VerificationStatus status);
}
