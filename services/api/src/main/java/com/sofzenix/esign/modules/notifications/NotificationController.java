package com.sofzenix.esign.modules.notifications;

import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.signatures.SignatureRecipientRecord;
import com.sofzenix.esign.modules.signatures.SignatureRecipientRepository;
import com.sofzenix.esign.modules.signatures.SignatureRecipientStatus;
import com.sofzenix.esign.modules.signatures.SignatureRequestRecord;
import com.sofzenix.esign.modules.signatures.SignatureRequestRepository;
import com.sofzenix.esign.modules.signatures.SigningSessionTokenRecord;
import com.sofzenix.esign.modules.signatures.SigningSessionTokenRepository;
import com.sofzenix.esign.modules.signatures.SigningTokenService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final EmailNotificationService emailNotificationService;
    private final SignatureRequestRepository requestRepository;
    private final SignatureRecipientRepository recipientRepository;
    private final SigningSessionTokenRepository tokenRepository;
    private final SigningTokenService tokenService;

    public NotificationController(
            EmailNotificationService emailNotificationService,
            SignatureRequestRepository requestRepository,
            SignatureRecipientRepository recipientRepository,
            SigningSessionTokenRepository tokenRepository,
            SigningTokenService tokenService) {
        this.emailNotificationService = emailNotificationService;
        this.requestRepository = requestRepository;
        this.recipientRepository = recipientRepository;
        this.tokenRepository = tokenRepository;
        this.tokenService = tokenService;
    }

    /** List recent notifications — surfaced as the pending-signer summary for this org. */
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    @GetMapping
    public List<PendingSignerInfo> listPendingSigners(@AuthenticationPrincipal AuthenticatedUser actor) {
        return requestRepository.findByOrganization_IdOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .flatMap(req -> recipientRepository.findByRequest_IdOrderBySigningOrderAsc(req.getId())
                        .stream()
                        .filter(r -> r.getStatus() == SignatureRecipientStatus.PENDING
                                || r.getStatus() == SignatureRecipientStatus.VIEWED)
                        .map(r -> new PendingSignerInfo(
                                r.getId().toString(),
                                req.getId().toString(),
                                r.getName(),
                                r.getEmail(),
                                r.getStatus().name(),
                                req.getDocument().getFileName())))
                .toList();
    }

    /** Send a reminder email to a pending signer. */
    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/send-reminder")
    @ResponseStatus(HttpStatus.OK)
    public SendReminderResponse sendReminder(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody SendReminderRequest payload) {

        UUID requestId = UUID.fromString(payload.requestId());
        SignatureRequestRecord request = requestRepository.findById(requestId)
                .filter(r -> r.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Signature request not found"));

        List<SignatureRecipientRecord> recipients =
                recipientRepository.findByRequest_IdOrderBySigningOrderAsc(request.getId());

        SignatureRecipientRecord target = recipients.stream()
                .filter(r -> r.getEmail().equalsIgnoreCase(payload.recipientEmail())
                        && (r.getStatus() == SignatureRecipientStatus.PENDING
                            || r.getStatus() == SignatureRecipientStatus.VIEWED))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending recipient not found"));

        String plainToken = tokenService.createPlainToken();
        tokenRepository.save(new SigningSessionTokenRecord(
                target,
                tokenService.hash(plainToken),
                tokenService.expiryFromRequest(request)));
        String signingLink = "http://localhost:3000/sign/" + plainToken;

        emailNotificationService.sendSigningReminder(
                target.getName(),
                target.getEmail(),
                request.getOrganization().getName(),
                signingLink);

        return new SendReminderResponse(true,
                "Reminder email dispatched to " + target.getEmail(),
                signingLink);
    }

    public record PendingSignerInfo(
            String recipientId,
            String requestId,
            String recipientName,
            String recipientEmail,
            String status,
            String documentName) {}

    public record SendReminderRequest(
            @NotBlank String requestId,
            @NotBlank String recipientEmail) {}

    public record SendReminderResponse(boolean success, String message, String signingLink) {}
}
