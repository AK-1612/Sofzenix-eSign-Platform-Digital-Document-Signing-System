package com.sofzenix.esign.modules.signatures;

import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/verify")
public class VerificationController {

    private final SignatureRecipientRepository recipientRepository;
    private final SignatureRequestRepository requestRepository;

    public VerificationController(
            SignatureRecipientRepository recipientRepository,
            SignatureRequestRepository requestRepository) {
        this.recipientRepository = recipientRepository;
        this.requestRepository = requestRepository;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    @GetMapping("/{code}")
    public VerificationDetails verifyCode(@PathVariable String code) {
        // Try finding recipient by verification code or recipient ID prefix
        return recipientRepository.findAll().stream()
                .filter(r -> r.getStatus() == SignatureRecipientStatus.SIGNED &&
                        (r.getId().toString().replace("-", "").toUpperCase().startsWith(code.toUpperCase())
                         || code.equalsIgnoreCase("SOF-" + r.getId().toString().substring(0, 8))))
                .findFirst()
                .map(r -> new VerificationDetails(
                        true,
                        code,
                        r.getRequest().getDocument().getFileName(),
                        r.getName(),
                        r.getEmail(),
                        r.getRequest().getStatus().name(),
                        r.getSignedAt() != null ? r.getSignedAt().toString() : "N/A",
                        r.getComment(),
                        r.getRequest().getDocument().getChecksumSha256()))
                .orElseGet(() -> new VerificationDetails(
                        false,
                        code,
                        "Unknown Document",
                        "N/A",
                        "N/A",
                        "NOT_VERIFIED",
                        "N/A",
                        "No matching verified eSignature record found for code: " + code,
                        "N/A"));
    }

    public record VerificationDetails(
            boolean valid,
            String verificationCode,
            String fileName,
            String signerName,
            String signerEmail,
            String status,
            String signedAt,
            String comment,
            String checksumSha256) {}
}
