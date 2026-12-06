package com.sofzenix.esign.modules.documents;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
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
    private final DocumentVersionRepository versionRepository;
    private final PlatformUserRepository userRepository;
    private final DocumentStorage documentStorage;
    private final DocumentScanner documentScanner;
    private final AuditService auditService;

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentVersionRepository versionRepository,
            PlatformUserRepository userRepository,
            DocumentStorage documentStorage,
            DocumentScanner documentScanner,
            AuditService auditService) {
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.userRepository = userRepository;
        this.documentStorage = documentStorage;
        this.documentScanner = documentScanner;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<DocumentSummary> list(AuthenticatedUser actor, String query) {
        List<DocumentRecord> docs = (query == null || query.isBlank())
                ? documentRepository.findByOrganization_IdOrderByUploadedAtDesc(actor.organizationId())
                : documentRepository.findByOrganization_IdAndFileNameContainingIgnoreCaseOrderByUploadedAtDesc(
                        actor.organizationId(), query.trim());
        return docs.stream()
                .filter(d -> d.getStatus() != DocumentStatus.DELETED)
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

    @Transactional(readOnly = true)
    public List<DocumentVersionSummary> listVersions(AuthenticatedUser actor, UUID documentId) {
        DocumentRecord document = requireOwnedDocument(actor, documentId);
        List<DocumentVersionSummary> versions = versionRepository.findByDocument_IdOrderByVersionNumberDesc(document.getId())
                .stream()
                .map(DocumentVersionSummary::from)
                .toList();
        if (versions.isEmpty()) {
            return List.of(new DocumentVersionSummary(
                    document.getId(),
                    document.getVersion(),
                    document.getChecksumSha256(),
                    document.getSizeBytes(),
                    document.getOwner().getFullName(),
                    document.getUploadedAt()));
        }
        return versions;
    }

    @Transactional
    public DocumentSummary uploadVersion(AuthenticatedUser actor, UUID documentId, MultipartFile file) {
        DocumentRecord document = requireOwnedDocument(actor, documentId);
        PlatformUser owner = requireActorUser(actor);
        String contentType = validateAndReadType(file);
        String fileName = sanitizeFileName(file.getOriginalFilename());

        try {
            byte[] bytes = file.getBytes();
            documentScanner.scan(fileName, bytes);

            if (versionRepository.findByDocument_IdOrderByVersionNumberDesc(document.getId()).isEmpty()) {
                versionRepository.save(new DocumentVersionRecord(
                        document,
                        document.getVersion(),
                        document.getStorageKey(),
                        document.getChecksumSha256(),
                        document.getSizeBytes(),
                        document.getOwner()));
            }

            StoredDocument storedDocument = documentStorage.store(
                    actor.organizationId(),
                    fileName,
                    new ByteArrayInputStream(bytes));
            document.updateVersion(
                    storedDocument.storageKey(),
                    storedDocument.checksumSha256(),
                    storedDocument.sizeBytes(),
                    fileName,
                    contentType);
            DocumentRecord saved = documentRepository.save(document);

            versionRepository.save(new DocumentVersionRecord(
                    saved,
                    saved.getVersion(),
                    storedDocument.storageKey(),
                    storedDocument.checksumSha256(),
                    storedDocument.sizeBytes(),
                    owner));

            auditService.record(owner.getOrganization(), owner, AuditEventType.DOCUMENT_VERSION_UPLOADED, "document", saved.getId());
            return DocumentSummary.from(saved);
        } catch (IOException ex) {
            throw new DocumentStorageException("Unable to read uploaded document version", ex);
        }
    }

    @Transactional
    public DocumentSummary upload(AuthenticatedUser actor, MultipartFile file) {
        String contentType = validateAndReadType(file);
        String fileName = sanitizeFileName(file.getOriginalFilename());
        PlatformUser owner = requireActorUser(actor);

        try {
            byte[] bytes = file.getBytes();
            documentScanner.scan(fileName, bytes);

            StoredDocument storedDocument = documentStorage.store(
                    actor.organizationId(),
                    fileName,
                    new ByteArrayInputStream(bytes));

            DocumentRecord document = new DocumentRecord(
                    owner.getOrganization(),
                    owner,
                    fileName,
                    contentType,
                    storedDocument.storageKey(),
                    storedDocument.checksumSha256(),
                    storedDocument.sizeBytes());
            DocumentRecord savedDocument = documentRepository.save(document);

            versionRepository.save(new DocumentVersionRecord(
                    savedDocument,
                    1,
                    storedDocument.storageKey(),
                    storedDocument.checksumSha256(),
                    storedDocument.sizeBytes(),
                    owner));

            auditService.record(owner.getOrganization(), owner, AuditEventType.DOCUMENT_UPLOADED, "document", savedDocument.getId());
            return DocumentSummary.from(savedDocument);
        } catch (IOException ex) {
            throw new DocumentStorageException("Unable to read uploaded document", ex);
        }
    }

    private String validateAndReadType(MultipartFile file) {
        if (file.isEmpty()) {
            throw new DocumentStorageException("Uploaded document is empty", null);
        }
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        if (!SUPPORTED_TYPES.contains(contentType)) {
            throw new UnsupportedDocumentTypeException(contentType);
        }
        return contentType;
    }

    private String sanitizeFileName(String originalFilename) {
        return (originalFilename == null || originalFilename.isBlank()) ? "document" : originalFilename;
    }

    private PlatformUser requireActorUser(AuthenticatedUser actor) {
        PlatformUser owner = userRepository.findById(actor.userId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
        if (owner.getOrganization() == null || !owner.getOrganization().getId().equals(actor.organizationId())) {
            throw new IllegalStateException("Authenticated user is not attached to the expected organization");
        }
        return owner;
    }

    public record DocumentContent(String fileName, String contentType, java.io.InputStream stream, long sizeBytes) {}

    public record DocumentVersionSummary(
            UUID id,
            int versionNumber,
            String checksumSha256,
            long sizeBytes,
            String uploadedByName,
            Instant createdAt) {

        static DocumentVersionSummary from(DocumentVersionRecord record) {
            return new DocumentVersionSummary(
                    record.getId(),
                    record.getVersionNumber(),
                    record.getChecksumSha256(),
                    record.getSizeBytes(),
                    record.getUploadedBy().getFullName(),
                    record.getCreatedAt());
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
            Instant uploadedAt) {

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
