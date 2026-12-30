package com.placement.tracker.service;

import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.dto.response.StudentDocumentResponse;
import com.placement.tracker.enums.DocumentType;
import com.placement.tracker.enums.VerificationStatus;
import com.placement.tracker.request.VerifyDocumentRequest;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface StudentDocumentService {
    StudentDocumentResponse uploadDocument(Long studentUserId, DocumentType documentType, String title, MultipartFile file);
    List<StudentDocumentResponse> getMyDocuments(Long studentUserId);
    void deleteMyDocument(Long studentUserId, Long documentId);
    Resource loadDocumentResource(Long documentId, Long requesterUserId, boolean isAdmin);
    StudentDocumentResponse getDocumentMetadata(Long documentId, Long requesterUserId, boolean isAdmin);
    PagedResponse<StudentDocumentResponse> getDocumentsForAdmin(VerificationStatus status, int page, int size);
    StudentDocumentResponse verifyDocument(Long documentId, VerifyDocumentRequest request, Long adminUserId);
}
