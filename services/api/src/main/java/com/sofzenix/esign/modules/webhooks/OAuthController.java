package com.sofzenix.esign.modules.webhooks;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.sofzenix.esign.modules.audit.AuditEventType;
import com.sofzenix.esign.modules.audit.AuditService;
import com.sofzenix.esign.modules.auth.InvalidCredentialsException;
import com.sofzenix.esign.modules.auth.JwtService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/oauth")
public class OAuthController {

    private final ApiKeyRepository apiKeyRepository;
    private final JwtService jwtService;
    private final AuditService auditService;

    public OAuthController(
            ApiKeyRepository apiKeyRepository,
            JwtService jwtService,
            AuditService auditService) {
        this.apiKeyRepository = apiKeyRepository;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @PostMapping("/token")
    public OAuthTokenResponse token(@Valid @RequestBody OAuthTokenRequest request) {
        if (!"client_credentials".equals(request.grantType())) {
            throw new InvalidCredentialsException();
        }
        String keyHash = sha256(request.clientSecret().trim());
        ApiKeyRecord keyRecord = apiKeyRepository.findActiveByKeyHashWithRelations(keyHash)
                .orElseThrow(InvalidCredentialsException::new);

        if (request.clientId() != null && !request.clientId().isBlank()
                && !keyRecord.getKeyPrefix().equals(request.clientId().trim())
                && !keyRecord.getId().toString().equals(request.clientId().trim())) {
            throw new InvalidCredentialsException();
        }

        String accessToken = jwtService.createAccessToken(keyRecord.getCreatedBy());
        auditService.record(
                keyRecord.getOrganization(),
                keyRecord.getCreatedBy(),
                AuditEventType.OAUTH_TOKEN_ISSUED,
                "api_key",
                keyRecord.getId());

        return new OAuthTokenResponse(accessToken, "Bearer", 3600, "esign:read esign:write");
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record OAuthTokenRequest(
            @NotBlank String grantType,
            String clientId,
            @NotBlank String clientSecret) {
    }

    public record OAuthTokenResponse(
            String accessToken,
            String tokenType,
            long expiresIn,
            String scope) {
    }
}
