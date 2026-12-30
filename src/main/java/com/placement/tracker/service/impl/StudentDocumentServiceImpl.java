package com.placement.tracker.service.impl;

import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.dto.response.StudentDocumentResponse;
import com.placement.tracker.entity.Student;
import com.placement.tracker.entity.StudentDocument;
import com.placement.tracker.entity.User;
import com.placement.tracker.enums.DocumentType;
import com.placement.tracker.enums.VerificationStatus;
import com.placement.tracker.exception.BadRequestException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.StudentDocumentRepository;
import com.placement.tracker.repository.StudentRepository;
import com.placement.tracker.repository.UserRepository;
import com.placement.tracker.request.VerifyDocumentRequest;
import com.placement.tracker.service.NotificationService;
import com.placement.tracker.service.StudentDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentDocumentServiceImpl implements StudentDocumentService {

    private final StudentDocumentRepository documentRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private static final long MAX_DOC_SIZE_BYTES = 5L * 1024 * 1024; // 5MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg"
    );

    @Override
    public StudentDocumentResponse uploadDocument(Long studentUserId, DocumentType documentType, String title, MultipartFile file) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please attach a file to upload.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only PDF, PNG, and JPEG files are allowed.");
        }
        if (file.getSize() > MAX_DOC_SIZE_BYTES) {
            throw new BadRequestException("File size must not exceed 5MB.");
        }

        String ext = switch (contentType.toLowerCase()) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            default -> throw new BadRequestException("Unsupported file type.");
        };

        String safeFileName = documentType.name().toLowerCase() + "_" + student.getRollNumber().replaceAll("[^a-zA-Z0-9_-]", "_")
                + "_" + UUID.randomUUID() + ext;

        Path baseDir = Paths.get(uploadDir, "documents").toAbsolutePath().normalize();
        Path targetPath = baseDir.resolve(safeFileName).normalize();
        if (!targetPath.startsWith(baseDir)) {
            throw new BadRequestException("Invalid file path.");
        }

        try {
            Files.createDirectories(baseDir);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new RuntimeException("Could not store the document.", ex);
        }

        StudentDocument doc = StudentDocument.builder()
                .student(student)
                .documentType(documentType)
                .title(title != null && !title.isBlank() ? title.trim() : documentType.name())
                .fileName(safeFileName)
                .storedPath(targetPath.toString())
                .contentType(contentType)
                .fileSizeBytes(file.getSize())
                .verificationStatus(VerificationStatus.PENDING)
                .build();

        doc = documentRepository.save(doc);

        if (documentType == DocumentType.RESUME) {
            student.setResumeUrl("/api/documents/" + doc.getId() + "/download");
            studentRepository.save(student);
        }

        return toResponse(doc);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentDocumentResponse> getMyDocuments(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));
        return documentRepository.findByStudentIdOrderByUploadedAtDesc(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public void deleteMyDocument(Long studentUserId, Long documentId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));
        StudentDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));

        if (!doc.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("You do not have permission to delete this document.");
        }

        try {
            Files.deleteIfExists(Paths.get(doc.getStoredPath()));
        } catch (IOException ignored) {
        }
        documentRepository.delete(doc);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource loadDocumentResource(Long documentId, Long requesterUserId, boolean isAdmin) {
        StudentDocument doc = getAuthorizedDocument(documentId, requesterUserId, isAdmin);
        try {
            Path filePath = Paths.get(doc.getStoredPath()).toAbsolutePath().normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Document file not found on storage.");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Document file not found.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDocumentResponse getDocumentMetadata(Long documentId, Long requesterUserId, boolean isAdmin) {
        return toResponse(getAuthorizedDocument(documentId, requesterUserId, isAdmin));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StudentDocumentResponse> getDocumentsForAdmin(VerificationStatus status, int page, int size) {
        Page<StudentDocument> result = (status == null)
                ? documentRepository.findAll(PageRequest.of(page, size, Sort.by("uploadedAt").descending()))
                : documentRepository.findByVerificationStatus(status, PageRequest.of(page, size, Sort.by("uploadedAt").descending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    public StudentDocumentResponse verifyDocument(Long documentId, VerifyDocumentRequest request, Long adminUserId) {
        StudentDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        doc.setVerificationStatus(request.getVerificationStatus());
        doc.setVerificationRemarks(request.getRemarks());
        doc.setVerifiedBy(admin);
        doc.setVerifiedAt(LocalDateTime.now());
        doc = documentRepository.save(doc);

        notificationService.sendNotification(
                doc.getStudent().getUser().getId(),
                "Document " + request.getVerificationStatus().name(),
                "Your document '" + doc.getTitle() + "' has been marked as " + request.getVerificationStatus().name()
                        + (request.getRemarks() != null ? ": " + request.getRemarks() : "."),
                "DOCUMENT_VERIFICATION",
                doc.getId());

        return toResponse(doc);
    }

    private StudentDocument getAuthorizedDocument(Long documentId, Long requesterUserId, boolean isAdmin) {
        StudentDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));
        if (!isAdmin && !doc.getStudent().getUser().getId().equals(requesterUserId)) {
            throw new AccessDeniedException("You do not have permission to access this document.");
        }
        return doc;
    }

    private StudentDocumentResponse toResponse(StudentDocument doc) {
        return StudentDocumentResponse.builder()
                .id(doc.getId())
                .studentId(doc.getStudent().getId())
                .studentName(doc.getStudent().getUser().getName())
                .rollNumber(doc.getStudent().getRollNumber())
                .documentType(doc.getDocumentType())
                .title(doc.getTitle())
                .fileName(doc.getFileName())
                .contentType(doc.getContentType())
                .fileSizeBytes(doc.getFileSizeBytes())
                .verificationStatus(doc.getVerificationStatus())
                .verificationRemarks(doc.getVerificationRemarks())
                .verifiedAt(doc.getVerifiedAt())
                .uploadedAt(doc.getUploadedAt())
                .build();
    }
}
