package com.placement.tracker.dto.response;

import com.placement.tracker.enums.DocumentType;
import com.placement.tracker.enums.VerificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StudentDocumentResponse {
    private Long id;
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private DocumentType documentType;
    private String title;
    private String fileName;
    private String contentType;
    private Long fileSizeBytes;
    private VerificationStatus verificationStatus;
    private String verificationRemarks;
    private LocalDateTime verifiedAt;
    private LocalDateTime uploadedAt;
}
