package com.sofzenix.esign.modules.admin;

import java.time.Instant;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.Organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "admin_banners")
public class AdminBannerRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant createdAt;

    protected AdminBannerRecord() {
    }

    public AdminBannerRecord(Organization organization, String title, String message) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.title = title;
        this.message = message;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }

    public void deactivate() { this.active = false; }
}
