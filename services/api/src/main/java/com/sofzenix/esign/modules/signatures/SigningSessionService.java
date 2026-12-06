package com.sofzenix.esign.modules.signatures;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.sofzenix.esign.modules.audit.AuditEventType;
import com.sofzenix.esign.modules.audit.AuditService;

import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.documents.DocumentRecord;
import com.sofzenix.esign.modules.documents.DocumentStorage;
import com.sofzenix.esign.modules.documents.StoredDocument;
import com.sofzenix.esign.modules.notifications.EmailNotificationService;
import com.sofzenix.esign.modules.webhooks.WebhookService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SigningSessionService {

    private final SigningSessionTokenRepository tokenRepository;
    private final SignatureRecipientRepository recipientRepository;
    private final SigningSessionTokenRepository signingTokenRepository;
    private final SigningTokenService tokenService;
    private final AuditService auditService;
    private final DocumentStorage documentStorage;
    private final PdfSignatureStamper signatureStamper;
    private final EmailNotificationService emailNotificationService;
    private final WebhookService webhookService;

    public SigningSessionService(
            SigningSessionTokenRepository tokenRepository,
            SignatureRecipientRepository recipientRepository,
            SigningSessionTokenRepository signingTokenRepository,
            SigningTokenService tokenService,
            AuditService auditService,
            DocumentStorage documentStorage,
            PdfSignatureStamper signatureStamper,
            EmailNotificationService emailNotificationService,
            WebhookService webhookService) {
        this.tokenRepository = tokenRepository;
        this.recipientRepository = recipientRepository;
        this.signingTokenRepository = signingTokenRepository;
        this.tokenService = tokenService;
        this.auditService = auditService;
        this.documentStorage = documentStorage;
        this.signatureStamper = signatureStamper;
        this.emailNotificationService = emailNotificationService;
        this.webhookService = webhookService;
    }

    @Transactional(readOnly = true)
    public GuestDocumentContent loadGuestContent(String token) {
        SigningSessionTokenRecord sessionToken = requireActiveToken(token);
        DocumentRecord document = sessionToken.getRecipient().getRequest().getDocument();
        java.io.InputStream stream = documentStorage.load(document.getStorageKey());
        return new GuestDocumentContent(document.getFileName(), document.getContentType(), stream, document.getSizeBytes());
    }

    @Transactional
    public SigningSessionSummary view(String token, String ipAddress, String userAgent) {
        SigningSessionTokenRecord sessionToken = requireActiveToken(token);
        SignatureRecipientRecord recipient = sessionToken.getRecipient();
        recipient.markViewed();
        auditService.record(
                recipient.getRequest().getOrganization(), null,
                AuditEventType.SIGNER_VIEWED_DOCUMENT, "document",
                recipient.getRequest().getDocument().getId(),
                ipAddress, userAgent);
        return SigningSessionSummary.from(recipient);
    }

    @Transactional
    public SigningSessionSummary complete(
            String token,
            SigningSessionController.CompleteRequest requestPayload,
            String ipAddress,
            String userAgent) {
        SigningSessionTokenRecord sessionToken = requireActiveToken(token);
        SignatureRecipientRecord recipient = sessionToken.getRecipient();

        // Sequential enforcement: block if a prior recipient in the same request hasn't signed yet
        enforceSequentialOrder(recipient);

        String comment = requestPayload != null ? requestPayload.comment() : null;
        String signatureType = requestPayload != null && requestPayload.signatureType() != null ? requestPayload.signatureType() : "DRAWN";
        String signatureData = requestPayload != null ? requestPayload.signatureData() : "";
        String initials = requestPayload != null ? requestPayload.initials() : "";

        recipient.markSigned(comment);
        sessionToken.markUsed();

        // Stamp electronic signature certificate & QR verification onto document file
        DocumentRecord doc = recipient.getRequest().getDocument();
        String verificationCode = "SOF-" + recipient.getId().toString().substring(0, 8).toUpperCase();
        try (java.io.InputStream originalStream = documentStorage.load(doc.getStorageKey())) {
            byte[] stampedBytes = signatureStamper.stamp(
                    originalStream,
                    recipient.getName(),
                    recipient.getEmail(),
                    signatureType,
                    signatureData,
                    initials,
                    verificationCode,
                    ipAddress,
                    Instant.now().toString());

            // Save updated stamped version back to storage
            StoredDocument newStored = documentStorage.storeWithKey(doc.getStorageKey(), new java.io.ByteArrayInputStream(stampedBytes));
            doc.updateChecksumAndSize(newStored.checksumSha256(), newStored.sizeBytes());
        } catch (Exception ex) {
            // Log & continue if non-fatal
        }

        SignatureRequestRecord req = recipient.getRequest();
        updateRequestStatus(req);

        // If all signed, notify the request creator
        if (req.getStatus() == SignatureRequestStatus.COMPLETED) {
            PlatformUser creator = req.getCreatedBy();
            emailNotificationService.sendCompletionNotice(
                    creator.getFullName(), creator.getEmail(),
                    req.getDocument().getFileName(),
                    req.getOrganization().getName());
        }

        auditService.record(
                req.getOrganization(), null,
                AuditEventType.SIGNER_SIGNED_DOCUMENT, "document",
                req.getDocument().getId(),
                ipAddress, userAgent);

        webhookService.dispatchEvent(req.getOrganization().getId(), "document.signed", Map.of(
                "requestId", req.getId().toString(),
                "documentId", req.getDocument().getId().toString(),
                "recipientEmail", recipient.getEmail(),
                "verificationCode", verificationCode));
        if (req.getStatus() == SignatureRequestStatus.COMPLETED) {
            webhookService.dispatchEvent(req.getOrganization().getId(), "document.completed", Map.of(
                    "requestId", req.getId().toString(),
                    "documentId", req.getDocument().getId().toString(),
                    "fileName", req.getDocument().getFileName()));
        }
        return SigningSessionSummary.from(recipient);
    }

    public record GuestDocumentContent(String fileName, String contentType, java.io.InputStream stream, long sizeBytes) {}


    @Transactional
    public SigningSessionSummary reject(String token, String comment, String ipAddress, String userAgent) {
        SigningSessionTokenRecord sessionToken = requireActiveToken(token);
        SignatureRecipientRecord recipient = sessionToken.getRecipient();
        recipient.markRejected(comment);
        sessionToken.markUsed();
        SignatureRequestRecord req = recipient.getRequest();
        req.markRejected();

        // Notify the request creator about the rejection
        PlatformUser creator = req.getCreatedBy();
        emailNotificationService.sendRejectionNotice(
                creator.getFullName(), creator.getEmail(),
                recipient.getName(), req.getDocument().getFileName(),
                comment, req.getOrganization().getName());

        auditService.record(
                req.getOrganization(), null,
                AuditEventType.SIGNER_REJECTED_DOCUMENT, "document",
                req.getDocument().getId(),
                ipAddress, userAgent);
        webhookService.dispatchEvent(req.getOrganization().getId(), "document.rejected", Map.of(
                "requestId", req.getId().toString(),
                "documentId", req.getDocument().getId().toString(),
                "recipientEmail", recipient.getEmail(),
                "comment", comment != null ? comment : ""));
        return SigningSessionSummary.from(recipient);
    }

    @Transactional
    public SigningSessionSummary approve(String token, String comment, String ipAddress, String userAgent) {
        SigningSessionTokenRecord sessionToken = requireActiveToken(token);
        SignatureRecipientRecord recipient = sessionToken.getRecipient();
        enforceSequentialOrder(recipient);
        recipient.markSigned(comment != null && !comment.isBlank() ? comment : "Approved");
        sessionToken.markUsed();
        SignatureRequestRecord req = recipient.getRequest();
        updateRequestStatus(req);

        auditService.record(
                req.getOrganization(), null,
                AuditEventType.SIGNER_APPROVED_DOCUMENT, "document",
                req.getDocument().getId(),
                ipAddress, userAgent);
        webhookService.dispatchEvent(req.getOrganization().getId(), "document.approved", Map.of(
                "requestId", req.getId().toString(),
                "documentId", req.getDocument().getId().toString(),
                "recipientEmail", recipient.getEmail()));
        return SigningSessionSummary.from(recipient);
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private SigningSessionTokenRecord requireActiveToken(String token) {
        SigningSessionTokenRecord sessionToken = tokenRepository.findByTokenHash(tokenService.hash(token))
                .orElseThrow(SigningSessionNotFoundException::new);

        // Expiry enforcement: treat expired tokens as not found
        if (sessionToken.isUsed() || sessionToken.isExpired()) {
            // If the request itself hasn't been marked expired yet, do it now
            if (sessionToken.isExpired()) {
                SignatureRequestRecord request = sessionToken.getRecipient().getRequest();
                request.markExpired();
            }
            throw new SigningSessionNotFoundException();
        }

        return sessionToken;
    }

    /**
     * For SEQUENTIAL workflows, a recipient at order N may not sign until all
     * recipients at order < N have status SIGNED.
     */
    private void enforceSequentialOrder(SignatureRecipientRecord recipient) {
        SignatureRequestRecord request = recipient.getRequest();
        if (request.getSigningMode() != SigningMode.SEQUENTIAL) {
            return;
        }
        int myOrder = recipient.getSigningOrder();
        if (myOrder <= 1) {
            return; // First in sequence — always allowed
        }
        List<SignatureRecipientRecord> predecessors = recipientRepository
                .findByRequest_IdOrderBySigningOrderAsc(request.getId())
                .stream()
                .filter(r -> r.getSigningOrder() < myOrder)
                .toList();
        boolean predecessorsPending = predecessors.stream()
                .anyMatch(r -> r.getStatus() != SignatureRecipientStatus.SIGNED);
        if (predecessorsPending) {
            throw new SigningSessionNotFoundException(); // re-use 404 pattern — token exists but not yet your turn
        }
    }

    private void updateRequestStatus(SignatureRequestRecord request) {
        List<SignatureRecipientRecord> recipients =
                recipientRepository.findByRequest_IdOrderBySigningOrderAsc(request.getId());
        boolean allSigned = recipients.stream()
                .allMatch(r -> r.getStatus() == SignatureRecipientStatus.SIGNED);
        if (allSigned) {
            request.markCompleted();
            request.getDocument().markCompleted();
            auditService.record(request.getOrganization(), null,
                    AuditEventType.DOCUMENT_COMPLETED, "document",
                    request.getDocument().getId());
            return;
        }
        request.markPartiallySigned();
    }

    // ── Response record ───────────────────────────────────────────────────────

    public record SigningSessionSummary(
            UUID requestId,
            UUID documentId,
            UUID recipientId,
            String recipientName,
            String recipientEmail,
            SignatureRecipientStatus recipientStatus,
            SignatureRequestStatus requestStatus,
            String comment,
            Instant expiresAt) {

        static SigningSessionSummary from(SignatureRecipientRecord recipient) {
            SignatureRequestRecord request = recipient.getRequest();
            return new SigningSessionSummary(
                    request.getId(),
                    request.getDocument().getId(),
                    recipient.getId(),
                    recipient.getName(),
                    recipient.getEmail(),
                    recipient.getStatus(),
                    request.getStatus(),
                    recipient.getComment(),
                    request.getExpiresAt());
        }
    }
}
