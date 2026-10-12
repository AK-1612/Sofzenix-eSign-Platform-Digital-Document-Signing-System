package com.sofzenix.esign.modules.webhooks;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.Organization;
import com.sofzenix.esign.modules.auth.PlatformUser;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "webhook_subscriptions")
public class WebhookSubscriptionRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private PlatformUser createdBy;

    @Column(nullable = false, length = 2000)
    private String targetUrl;

    /** Comma-separated list of event names, e.g. "document.signed,document.completed". */
    @Column(nullable = false, columnDefinition = "text")
    private String events;

    @Column(nullable = false, length = 64)
    private String secretKeyHash;

    @Column(nullable = false, length = 40)
    private String secretKeyPrefix;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant createdAt;

    protected WebhookSubscriptionRecord() {}

    public WebhookSubscriptionRecord(
            Organization organization,
            PlatformUser createdBy,
            String targetUrl,
            List<String> events,
            String secretKeyHash,
            String secretKeyPrefix) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.createdBy = createdBy;
        this.targetUrl = targetUrl;
        this.events = String.join(",", events);
        this.secretKeyHash = secretKeyHash;
        this.secretKeyPrefix = secretKeyPrefix;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public PlatformUser getCreatedBy() { return createdBy; }
    public String getTargetUrl() { return targetUrl; }
    public List<String> getEvents() { return Arrays.asList(events.split(",")); }
    public String getSecretKeyHash() { return secretKeyHash; }
    public String getSecretKeyPrefix() { return secretKeyPrefix; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }

    public void deactivate() {
        this.active = false;
    }
}
