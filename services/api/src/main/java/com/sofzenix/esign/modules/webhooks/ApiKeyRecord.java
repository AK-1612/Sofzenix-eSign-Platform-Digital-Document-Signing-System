package com.sofzenix.esign.modules.webhooks;

import java.time.Instant;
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
@Table(name = "api_keys")
public class ApiKeyRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private PlatformUser createdBy;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 64)
    private String keyHash;

    @Column(nullable = false, length = 40)
    private String keyPrefix;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant createdAt;

    protected ApiKeyRecord() {}

    public ApiKeyRecord(Organization organization, PlatformUser createdBy, String name, String keyHash, String keyPrefix) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.createdBy = createdBy;
        this.name = name;
        this.keyHash = keyHash;
        this.keyPrefix = keyPrefix;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public PlatformUser getCreatedBy() { return createdBy; }
    public String getName() { return name; }
    public String getKeyHash() { return keyHash; }
    public String getKeyPrefix() { return keyPrefix; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }

    public void revoke() {
        this.active = false;
    }
}
