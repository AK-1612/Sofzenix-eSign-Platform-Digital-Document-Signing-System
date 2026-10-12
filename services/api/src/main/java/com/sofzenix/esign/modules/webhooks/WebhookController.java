package com.sofzenix.esign.modules.webhooks;

import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.webhooks.WebhookService.ApiKeySummary;
import com.sofzenix.esign.modules.webhooks.WebhookService.CreatedApiKey;
import com.sofzenix.esign.modules.webhooks.WebhookService.WebhookSummary;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    // ── API Keys ──────────────────────────────────────────────────────────────

    @GetMapping("/api-keys")
    public List<ApiKeySummary> listApiKeys(@AuthenticationPrincipal AuthenticatedUser actor) {
        return webhookService.listApiKeys(actor);
    }

    @PostMapping("/api-keys")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedApiKey createApiKey(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody CreateApiKeyRequest payload) {
        return webhookService.createApiKey(actor, payload.name());
    }

    @DeleteMapping("/api-keys/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeApiKey(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        webhookService.revokeApiKey(actor, id);
    }

    // ── Webhooks ──────────────────────────────────────────────────────────────

    @GetMapping("/webhooks")
    public List<WebhookSummary> listWebhooks(@AuthenticationPrincipal AuthenticatedUser actor) {
        return webhookService.listWebhooks(actor);
    }

    @PostMapping("/webhooks")
    @ResponseStatus(HttpStatus.CREATED)
    public WebhookSummary createWebhook(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody CreateWebhookRequest payload) {
        return webhookService.createWebhook(actor, payload.targetUrl(), payload.events());
    }

    @DeleteMapping("/webhooks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWebhook(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        webhookService.deleteWebhook(actor, id);
    }

    // ── Request records ───────────────────────────────────────────────────────

    public record CreateApiKeyRequest(
            @NotBlank @Size(max = 200) String name) {}

    public record CreateWebhookRequest(
            @NotBlank @Size(max = 2000) String targetUrl,
            @NotEmpty List<String> events) {}
}
