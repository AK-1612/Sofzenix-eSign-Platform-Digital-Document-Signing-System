package com.sofzenix.esign.modules.webhooks;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.auth.PlatformUserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final ApiKeyRepository apiKeyRepository;
    private final WebhookSubscriptionRepository webhookRepository;
    private final PlatformUserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final SecureRandom secureRandom = new SecureRandom();

    public WebhookService(
            ApiKeyRepository apiKeyRepository,
            WebhookSubscriptionRepository webhookRepository,
            PlatformUserRepository userRepository,
            ObjectMapper objectMapper) {
        this.apiKeyRepository = apiKeyRepository;
        this.webhookRepository = webhookRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    // ── API Keys ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ApiKeySummary> listApiKeys(AuthenticatedUser actor) {
        return apiKeyRepository
                .findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(ApiKeySummary::from)
                .toList();
    }

    @Transactional
    public CreatedApiKey createApiKey(AuthenticatedUser actor, String name) {
        PlatformUser user = requireUser(actor);
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String plainKey = "sof_live_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String keyHash = sha256(plainKey);
        String keyPrefix = plainKey.substring(0, Math.min(20, plainKey.length())) + "...";

        ApiKeyRecord record = apiKeyRepository.save(
                new ApiKeyRecord(user.getOrganization(), user, name, keyHash, keyPrefix));
        // Return the full key only once at creation time
        return new CreatedApiKey(record.getId(), record.getName(), plainKey, keyPrefix, record.getCreatedAt(), true);
    }

    @Transactional
    public void revokeApiKey(AuthenticatedUser actor, UUID keyId) {
        apiKeyRepository.findById(keyId)
                .filter(k -> k.getOrganization().getId().equals(actor.organizationId()))
                .ifPresent(ApiKeyRecord::revoke);
    }

    // ── Webhooks ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<WebhookSummary> listWebhooks(AuthenticatedUser actor) {
        return webhookRepository
                .findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(WebhookSummary::from)
                .toList();
    }

    @Transactional
    public WebhookSummary createWebhook(AuthenticatedUser actor, String targetUrl, List<String> events) {
        PlatformUser user = requireUser(actor);
        byte[] bytes = new byte[20];
        secureRandom.nextBytes(bytes);
        String plainSecret = "whsec_" + HexFormat.of().formatHex(bytes);
        String secretHash = sha256(plainSecret);
        String secretPrefix = plainSecret.substring(0, Math.min(18, plainSecret.length())) + "...";

        WebhookSubscriptionRecord record = webhookRepository.save(
                new WebhookSubscriptionRecord(user.getOrganization(), user, targetUrl, events, secretHash, secretPrefix));
        return WebhookSummary.from(record);
    }

    @Transactional
    public void deleteWebhook(AuthenticatedUser actor, UUID webhookId) {
        webhookRepository.findById(webhookId)
                .filter(w -> w.getOrganization().getId().equals(actor.organizationId()))
                .ifPresent(WebhookSubscriptionRecord::deactivate);
    }

    public void dispatchEvent(UUID organizationId, String eventType, Map<String, Object> data) {
        List<WebhookSubscriptionRecord> subscriptions = webhookRepository
                .findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(organizationId)
                .stream()
                .filter(sub -> sub.getEvents().contains(eventType) || sub.getEvents().contains("*"))
                .toList();
        if (subscriptions.isEmpty()) {
            return;
        }

        String body;
        try {
            body = objectMapper.writeValueAsString(Map.of(
                    "event", eventType,
                    "timestamp", Instant.now().toString(),
                    "data", data));
        } catch (Exception ex) {
            log.warn("Failed to serialize webhook payload for {}", eventType, ex);
            return;
        }

        for (WebhookSubscriptionRecord sub : subscriptions) {
            try {
                String signature = hmacSha256(sub.getSecretKeyHash(), body);
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(sub.getTargetUrl()))
                        .timeout(Duration.ofSeconds(3))
                        .header("Content-Type", "application/json")
                        .header("X-Sofzenix-Event", eventType)
                        .header("X-Sofzenix-Signature", "sha256=" + signature)
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();
                httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                        .exceptionally(err -> {
                            log.debug("Webhook delivery failed for {}: {}", sub.getTargetUrl(), err.getMessage());
                            return null;
                        });
            } catch (Exception ex) {
                log.debug("Invalid webhook target {}: {}", sub.getTargetUrl(), ex.getMessage());
            }
        }
    }

    private String hmacSha256(String secret, String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private PlatformUser requireUser(AuthenticatedUser actor) {
        return userRepository.findById(actor.userId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash value", ex);
        }
    }

    // ── Response records ──────────────────────────────────────────────────────

    public record ApiKeySummary(String id, String name, String keyPrefix, String createdAt, boolean active) {
        static ApiKeySummary from(ApiKeyRecord r) {
            return new ApiKeySummary(r.getId().toString(), r.getName(), r.getKeyPrefix(),
                    r.getCreatedAt().toString(), r.isActive());
        }
    }

    public record CreatedApiKey(UUID id, String name, String fullKey, String keyPrefix, Instant createdAt, boolean active) {}

    public record WebhookSummary(String id, String targetUrl, List<String> events, String secretKey, boolean active) {
        static WebhookSummary from(WebhookSubscriptionRecord r) {
            return new WebhookSummary(r.getId().toString(), r.getTargetUrl(), r.getEvents(),
                    r.getSecretKeyPrefix(), r.isActive());
        }
    }
}
