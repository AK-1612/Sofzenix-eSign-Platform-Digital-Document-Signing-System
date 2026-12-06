package com.sofzenix.esign.modules.documents;

import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.documents.DocumentService.DocumentSummary;
import com.sofzenix.esign.modules.documents.DocumentService.DocumentVersionSummary;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public List<DocumentSummary> listDocuments(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @RequestParam(value = "q", required = false) String query) {
        return documentService.list(actor, query);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentSummary uploadDocument(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @RequestParam("file") MultipartFile file) {
        return documentService.upload(actor, file);
    }

    @GetMapping("/{id}/versions")
    public List<DocumentVersionSummary> listVersions(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        return documentService.listVersions(actor, id);
    }

    @PostMapping("/{id}/versions")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentSummary uploadVersion(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) {
        return documentService.uploadVersion(actor, id, file);
    }

    @GetMapping("/{id}/content")
    public org.springframework.http.ResponseEntity<org.springframework.core.io.InputStreamResource> downloadContent(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        DocumentService.DocumentContent content = documentService.loadContent(actor, id);
        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + content.fileName() + "\"")
                .contentType(org.springframework.http.MediaType.parseMediaType(content.contentType()))
                .contentLength(content.sizeBytes())
                .body(new org.springframework.core.io.InputStreamResource(content.stream()));
    }

    @PutMapping("/{id}/archive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveDocument(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        documentService.archive(actor, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocument(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        documentService.delete(actor, id);
    }
}
