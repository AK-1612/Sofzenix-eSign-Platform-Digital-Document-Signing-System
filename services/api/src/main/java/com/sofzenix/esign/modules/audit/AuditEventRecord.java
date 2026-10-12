package com.sofzenix.esign.modules.audit;

import java.time.Instant;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.Organization;
import com.sofzenix.esign.modules.auth.PlatformUser;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "audit_events")
public class AuditEventRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private PlatformUser actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 80)
    private AuditEventType eventType;

    @Column(nullable = false, length = 80)
    private String resourceType;

    private UUID resourceId;

    @Column(length = 80)
    private String ipAddress;

    @Column(columnDefinition = "text")
    private String userAgent;

    @Column(length = 128)
    private String eventHash;

    @Column(length = 128)
    private String previousEventHash;

    @Column(nullable = false)
    private Instant createdAt;

    protected AuditEventRecord() {
    }

    public AuditEventRecord(
            Organization organization,
            PlatformUser actor,
            AuditEventType eventType,
            String resourceType,
            UUID resourceId,
            String ipAddress,
            String userAgent,
            String previousEventHash,
            String eventHash,
            Instant createdAt) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.actor = actor;
        this.eventType = eventType;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.previousEventHash = previousEventHash;
        this.eventHash = eventHash;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public PlatformUser getActor() {
        return actor;
    }

    public AuditEventType getEventType() {
        return eventType;
    }

    public String getResourceType() {
        return resourceType;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getEventHash() {
        return eventHash;
    }

    public String getPreviousEventHash() {
        return previousEventHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
