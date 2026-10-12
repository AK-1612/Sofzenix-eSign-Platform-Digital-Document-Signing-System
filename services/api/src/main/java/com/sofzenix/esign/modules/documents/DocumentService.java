package com.sofzenix.esign.modules.documents;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.sofzenix.esign.modules.audit.AuditEventType;
import com.sofzenix.esign.modules.audit.AuditService;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.auth.PlatformUserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    private static final Set<String> SUPPORTED_TYPES = Set.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final DocumentRepository documentRepository;
    private final PlatformUserRepository userRepository;
    private final DocumentStorage documentStorage;
    private final AuditService auditService;

    public DocumentService(
            DocumentRepository documentRepository,
            PlatformUserRepository userRepository,
            DocumentStorage documentStorage,
            AuditService auditService) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.documentStorage = documentStorage;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<DocumentSummary> list(AuthenticatedUser actor) {
        return documentRepository.findByOrganization_IdOrderByUploadedAtDesc(actor.organizationId())
                .stream()
                .map(DocumentSummary::from)
                .toList();
    }

    @Transactional
    public void archive(AuthenticatedUser actor, UUID documentId) {
        DocumentRecord document = requireOwnedDocument(actor, documentId);
        document.archive();
    }

    @Transactional
    public void delete(AuthenticatedUser actor, UUID documentId) {
        DocumentRecord document = requireOwnedDocument(actor, documentId);
        document.delete();
    }

    private DocumentRecord requireOwnedDocument(AuthenticatedUser actor, UUID documentId) {
        return documentRepository.findById(documentId)
                .filter(d -> d.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(DocumentNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public DocumentContent loadContent(AuthenticatedUser actor, UUID documentId) {
        DocumentRecord document = requireOwnedDocument(actor, documentId);
        java.io.InputStream stream = documentStorage.load(document.getStorageKey());
        return new DocumentContent(document.getFileName(), document.getContentType(), stream, document.getSizeBytes());
    }

    @Transactional(readOnly = true)
    public DocumentRecord getDocument(UUID documentId) {
        return documentRepository.findById(documentId)
                .orElseThrow(DocumentNotFoundException::new);
    }

    public record DocumentContent(String fileName, String contentType, java.io.InputStream stream, long sizeBytes) {}


    @Transactional
    public DocumentSummary upload(AuthenticatedUser actor, MultipartFile file) {
        if (file.isEmpty()) {
            throw new DocumentStorageException("Uploaded document is empty", null);
        }

        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        if (!SUPPORTED_TYPES.contains(contentType)) {
            throw new UnsupportedDocumentTypeException(contentType);
        }
        String fileName = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                ? "document"
                : file.getOriginalFilename();

        PlatformUser owner = userRepository.findById(actor.userId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));

        if (owner.getOrganization() == null || !owner.getOrganization().getId().equals(actor.organizationId())) {
            throw new IllegalStateException("Authenticated user is not attached to the expected organization");
        }

        try {
            StoredDocument storedDocument = documentStorage.store(
                    actor.organizationId(),
                    fileName,
                    file.getInputStream());

            DocumentRecord document = new DocumentRecord(
                    owner.getOrganization(),
                    owner,
                    fileName,
                    contentType,
                    storedDocument.storageKey(),
                    storedDocument.checksumSha256(),
                    storedDocument.sizeBytes());
            DocumentRecord savedDocument = documentRepository.save(document);
            auditService.record(owner.getOrganization(), owner, AuditEventType.DOCUMENT_UPLOADED, "document", savedDocument.getId());
            return DocumentSummary.from(savedDocument);
        } catch (IOException ex) {
            throw new DocumentStorageException("Unable to read uploaded document", ex);
        }
    }

    public record DocumentSummary(
            UUID id,
            String fileName,
            String contentType,
            DocumentStatus status,
            int version,
            String checksumSha256,
            long sizeBytes,
            java.time.Instant uploadedAt) {

        static DocumentSummary from(DocumentRecord document) {
            return new DocumentSummary(
                    document.getId(),
                    document.getFileName(),
                    document.getContentType(),
                    document.getStatus(),
                    document.getVersion(),
                    document.getChecksumSha256(),
                    document.getSizeBytes(),
                    document.getUploadedAt());
        }
    }
}
