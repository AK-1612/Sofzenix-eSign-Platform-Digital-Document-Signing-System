package com.sofzenix.esign.modules.signatures;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.sofzenix.esign.modules.audit.AuditEventType;
import com.sofzenix.esign.modules.audit.AuditService;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.auth.PlatformUserRepository;
import com.sofzenix.esign.modules.documents.DocumentRecord;
import com.sofzenix.esign.modules.documents.DocumentRepository;
import com.sofzenix.esign.modules.notifications.EmailNotificationService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SignatureService {

    private final SignatureRequestRepository requestRepository;
    private final SignatureRecipientRepository recipientRepository;
    private final SigningSessionTokenRepository signingTokenRepository;
    private final SigningTokenService signingTokenService;
    private final DocumentRepository documentRepository;
    private final PlatformUserRepository userRepository;
    private final AuditService auditService;
    private final EmailNotificationService emailNotificationService;

    public SignatureService(
            SignatureRequestRepository requestRepository,
            SignatureRecipientRepository recipientRepository,
            SigningSessionTokenRepository signingTokenRepository,
            SigningTokenService signingTokenService,
            DocumentRepository documentRepository,
            PlatformUserRepository userRepository,
            AuditService auditService,
            EmailNotificationService emailNotificationService) {
        this.requestRepository = requestRepository;
        this.recipientRepository = recipientRepository;
        this.signingTokenRepository = signingTokenRepository;
        this.signingTokenService = signingTokenService;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.emailNotificationService = emailNotificationService;
    }

    @Transactional
    public SignatureRequestSummary create(AuthenticatedUser actor, CreateSignatureRequest command) {
        validateWorkflow(command);

        DocumentRecord document = documentRepository.findById(command.documentId())
                .filter(item -> item.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(DocumentNotAvailableForSigningException::new);

        PlatformUser createdBy = userRepository.findById(actor.userId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));

        SignatureRequestRecord request = requestRepository.save(new SignatureRequestRecord(
                document.getOrganization(),
                document,
                createdBy,
                command.signingMode(),
                command.expiresAt()));
        document.markPendingSignatures();

        List<SignatureRecipientRecord> recipients = command.recipients()
                .stream()
                .map(recipient -> new SignatureRecipientRecord(
                        request,
                        recipient.name().trim(),
                        recipient.email().trim().toLowerCase(Locale.ROOT),
                        signingOrder(command.signingMode(), recipient.signingOrder())))
                .toList();
        recipientRepository.saveAll(recipients);

        List<RecipientAccess> recipientAccess = recipients.stream()
                .map(recipient -> {
                    String plainToken = signingTokenService.createPlainToken();
                    signingTokenRepository.save(new SigningSessionTokenRecord(
                            recipient,
                            signingTokenService.hash(plainToken),
                            signingTokenService.expiryFromRequest(request)));
                    return new RecipientAccess(recipient.getId(), plainToken);
                })
                .toList();

        // Send signing invite emails to all recipients
        String orgName = document.getOrganization().getName();
        recipientAccess.forEach(access -> {
            String signingLink = "http://localhost:3000/sign/" + access.signingToken();
            String recipientName = recipients.stream()
                    .filter(r -> r.getId().equals(access.recipientId()))
                    .map(SignatureRecipientRecord::getName)
                    .findFirst().orElse("Signer");
            String recipientEmail = recipients.stream()
                    .filter(r -> r.getId().equals(access.recipientId()))
                    .map(SignatureRecipientRecord::getEmail)
                    .findFirst().orElse("");
            emailNotificationService.sendSigningInvite(recipientName, recipientEmail, orgName, signingLink);
        });

        auditService.record(document.getOrganization(), createdBy, AuditEventType.SIGNATURE_REQUEST_CREATED, "document", document.getId());
        return SignatureRequestSummary.from(request, recipients, recipientAccess);
    }

    @Transactional(readOnly = true)
    public List<SignatureRequestSummary> list(AuthenticatedUser actor) {
        return requestRepository.findByOrganization_IdOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(request -> SignatureRequestSummary.from(
                        request,
                        recipientRepository.findByRequest_IdOrderBySigningOrderAsc(request.getId()),
                        List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public SignatureRequestSummary get(AuthenticatedUser actor, UUID requestId) {
        SignatureRequestRecord request = requestRepository.findById(requestId)
                .filter(r -> r.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(SignatureRequestNotFoundException::new);
        List<SignatureRecipientRecord> recipients = recipientRepository.findByRequest_IdOrderBySigningOrderAsc(request.getId());
        return SignatureRequestSummary.from(request, recipients, List.of());
    }

    private int signingOrder(SigningMode signingMode, int requestedOrder) {
        if (signingMode == SigningMode.PARALLEL || signingMode == SigningMode.SINGLE_SIGNER) {
            return 1;
        }
        return Math.max(1, requestedOrder);
    }

    private void validateWorkflow(CreateSignatureRequest command) {
        if (command.signingMode() == SigningMode.SINGLE_SIGNER && command.recipients().size() != 1) {
            throw new InvalidSignatureWorkflowException("Single signer workflow requires exactly one recipient");
        }
        if (command.recipients().stream().anyMatch(recipient -> recipient.name().isBlank() || recipient.email().isBlank())) {
            throw new InvalidSignatureWorkflowException("Every recipient requires a name and email");
        }
    }

    public record CreateSignatureRequest(
            UUID documentId,
            SigningMode signingMode,
            Instant expiresAt,
            List<RecipientRequest> recipients) {
    }

    public record RecipientRequest(
            String name,
            String email,
            int signingOrder) {
    }

    public record SignatureRequestSummary(
            UUID id,
            UUID documentId,
            SigningMode signingMode,
            SignatureRequestStatus status,
            Instant expiresAt,
            Instant createdAt,
            List<RecipientSummary> recipients) {

        static SignatureRequestSummary from(
                SignatureRequestRecord request,
                List<SignatureRecipientRecord> recipients,
                List<RecipientAccess> recipientAccess) {
            return new SignatureRequestSummary(
                    request.getId(),
                    request.getDocument().getId(),
                    request.getSigningMode(),
                    request.getStatus(),
                    request.getExpiresAt(),
                    request.getCreatedAt(),
                    recipients.stream()
                            .map(recipient -> RecipientSummary.from(recipient, tokenFor(recipientAccess, recipient.getId())))
                            .toList());
        }

        private static String tokenFor(List<RecipientAccess> recipientAccess, UUID recipientId) {
            return recipientAccess.stream()
                    .filter(access -> access.recipientId().equals(recipientId))
                    .map(RecipientAccess::signingToken)
                    .findFirst()
                    .orElse(null);
        }
    }

    public record RecipientSummary(
            UUID id,
            String name,
            String email,
            int signingOrder,
            SignatureRecipientStatus status,
            String signingToken) {

        static RecipientSummary from(SignatureRecipientRecord recipient, String signingToken) {
            return new RecipientSummary(
                    recipient.getId(),
                    recipient.getName(),
                    recipient.getEmail(),
                    recipient.getSigningOrder(),
                    recipient.getStatus(),
                    signingToken);
        }
    }

    private record RecipientAccess(UUID recipientId, String signingToken) {
    }
}
