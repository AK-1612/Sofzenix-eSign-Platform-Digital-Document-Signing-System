package com.sofzenix.esign.modules.templates;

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
@Table(name = "templates")
public class TemplateRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private PlatformUser createdBy;

    @Column(nullable = false, length = 300)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 100)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TemplateStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected TemplateRecord() {
    }

    public TemplateRecord(Organization organization, PlatformUser createdBy, String name, String description, String category) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.createdBy = createdBy;
        this.name = name;
        this.description = description;
        this.category = category;
        this.status = TemplateStatus.ACTIVE;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public PlatformUser getCreatedBy() { return createdBy; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public TemplateStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String name, String description, String category) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.updatedAt = Instant.now();
    }

    public void archive() {
        this.status = TemplateStatus.ARCHIVED;
        this.updatedAt = Instant.now();
    }
}
