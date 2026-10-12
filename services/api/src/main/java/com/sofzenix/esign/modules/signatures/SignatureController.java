package com.sofzenix.esign.modules.signatures;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.signatures.SignatureService.SignatureRequestSummary;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/signature-requests")
public class SignatureController {

    private final SignatureService signatureService;

    public SignatureController(SignatureService signatureService) {
        this.signatureService = signatureService;
    }

    @GetMapping
    public List<SignatureRequestSummary> list(@AuthenticationPrincipal AuthenticatedUser actor) {
        return signatureService.list(actor);
    }

    @GetMapping("/{id}")
    public SignatureRequestSummary get(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        return signatureService.get(actor, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SignatureRequestSummary create(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody CreateSignatureRequest request) {
        return signatureService.create(actor, new SignatureService.CreateSignatureRequest(
                request.documentId(),
                request.signingMode(),
                request.expiresAt(),
                request.recipients().stream()
                        .map(recipient -> new SignatureService.RecipientRequest(
                                recipient.name(),
                                recipient.email(),
                                recipient.signingOrder()))
                        .toList()));
    }

    public record CreateSignatureRequest(
            @NotNull UUID documentId,
            @NotNull SigningMode signingMode,
            Instant expiresAt,
            @NotEmpty List<@Valid RecipientRequest> recipients) {
    }

    public record RecipientRequest(
            @NotBlank String name,
            @Email @NotBlank String email,
            int signingOrder) {
    }
}
