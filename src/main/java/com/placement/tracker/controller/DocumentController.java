package com.placement.tracker.controller;

import com.placement.tracker.dto.response.StudentDocumentResponse;
import com.placement.tracker.service.StudentDocumentService;
import com.placement.tracker.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/documents")
@Tag(name = "Documents", description = "Authenticated download of student resumes and verification documents")
public class DocumentController {

    private final StudentDocumentService documentService;

    public DocumentController(StudentDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download a student document (owner or admin only)")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = isAdmin();
        StudentDocumentResponse meta = documentService.getDocumentMetadata(id, userId, isAdmin);
        Resource resource = documentService.loadDocumentResource(id, userId, isAdmin);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + meta.getFileName() + "\"")
                .body(resource);
    }

    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SUPER_ADMIN"));
    }
}
