package com.sofzenix.esign.modules.audit;

import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.audit.AuditService.AuditEventSummary;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.PlatformUserRepository;
import com.sofzenix.esign.modules.documents.DocumentRecord;
import com.sofzenix.esign.modules.documents.DocumentRepository;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {

    private final AuditService auditService;
    private final DocumentRepository documentRepository;
    private final PlatformUserRepository userRepository;

    public AuditController(
            AuditService auditService,
            DocumentRepository documentRepository,
            PlatformUserRepository userRepository) {
        this.auditService = auditService;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/documents/{documentId}")
    public List<AuditEventSummary> documentAudit(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID documentId) {
        DocumentRecord document = documentRepository.findById(documentId)
                .filter(item -> item.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(AuditResourceNotFoundException::new);

        userRepository.findById(actor.userId())
                .ifPresent(user -> auditService.record(
                        document.getOrganization(),
                        user,
                        AuditEventType.AUDIT_REPORT_DOWNLOADED,
                        "document",
                        document.getId()));

        return auditService.findForDocument(documentId);
    }

    @GetMapping("/documents/{documentId}/export")
    public org.springframework.http.ResponseEntity<byte[]> exportDocumentAudit(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID documentId) {
        List<AuditEventSummary> events = documentAudit(actor, documentId);
        StringBuilder csv = new StringBuilder();
        csv.append("Event ID,Timestamp,Event Type,Resource Type,Resource ID,Event Hash,Previous Hash\n");
        for (AuditEventSummary e : events) {
            csv.append(String.format("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"\n",
                    e.id(), e.createdAt(), e.eventType(), e.resourceType(), e.resourceId(), e.eventHash(), e.previousEventHash() != null ? e.previousEventHash() : "N/A"));
        }
        byte[] bytes = csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit-certificate-" + documentId + ".csv\"")
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv"))
                .body(bytes);
    }
}

