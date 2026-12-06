package com.sofzenix.esign.modules.signatures;

import com.sofzenix.esign.modules.signatures.SigningSessionService.SigningSessionSummary;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/signing-sessions")
public class SigningSessionController {

    private final SigningSessionService signingSessionService;

    public SigningSessionController(SigningSessionService signingSessionService) {
        this.signingSessionService = signingSessionService;
    }

    @GetMapping("/{token}")
    public SigningSessionSummary view(@PathVariable String token, HttpServletRequest request) {
        return signingSessionService.view(token, resolveIp(request), request.getHeader("User-Agent"));
    }

    @GetMapping("/{token}/content")
    public org.springframework.http.ResponseEntity<org.springframework.core.io.InputStreamResource> viewContent(@PathVariable String token) {
        SigningSessionService.GuestDocumentContent content = signingSessionService.loadGuestContent(token);
        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + content.fileName() + "\"")
                .contentType(org.springframework.http.MediaType.parseMediaType(content.contentType()))
                .contentLength(content.sizeBytes())
                .body(new org.springframework.core.io.InputStreamResource(content.stream()));
    }

    @PostMapping("/{token}/complete")
    public SigningSessionSummary complete(
            @PathVariable String token,
            @RequestBody(required = false) CompleteRequest body,
            HttpServletRequest request) {
        return signingSessionService.complete(token, body, resolveIp(request), request.getHeader("User-Agent"));
    }

    @PostMapping("/{token}/reject")
    public SigningSessionSummary reject(
            @PathVariable String token,
            @RequestBody(required = false) RejectRequest body,
            HttpServletRequest request) {
        String comment = body != null ? body.comment() : null;
        return signingSessionService.reject(token, comment, resolveIp(request), request.getHeader("User-Agent"));
    }

    @PostMapping("/{token}/approve")
    public SigningSessionSummary approve(
            @PathVariable String token,
            @RequestBody(required = false) RejectRequest body,
            HttpServletRequest request) {
        String comment = body != null ? body.comment() : null;
        return signingSessionService.approve(token, comment, resolveIp(request), request.getHeader("User-Agent"));
    }

    /** Resolves the real client IP, honouring X-Forwarded-For when present. */
    private static String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public record CompleteRequest(
            String signatureType,
            String signatureData,
            String initials,
            String comment) {}
            
    public record RejectRequest(String comment) {}
}
