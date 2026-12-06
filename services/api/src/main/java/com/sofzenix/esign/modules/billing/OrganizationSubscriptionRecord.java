package com.sofzenix.esign.modules.billing;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.Organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "organization_subscriptions")
public class OrganizationSubscriptionRecord {

    @Id
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false, unique = true)
    private Organization organization;

    @Column(nullable = false, length = 40)
    private String planId;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(nullable = false)
    private Instant renewsAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected OrganizationSubscriptionRecord() {
    }

    public OrganizationSubscriptionRecord(Organization organization, String planId) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.planId = planId;
        this.status = "ACTIVE";
        this.renewsAt = Instant.now().plus(30, ChronoUnit.DAYS);
        this.updatedAt = Instant.now();
    }

    public void switchPlan(String planId) {
        this.planId = planId;
        this.status = "ACTIVE";
        this.renewsAt = Instant.now().plus(30, ChronoUnit.DAYS);
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public String getPlanId() {
        return planId;
    }

    public String getStatus() {
        return status;
    }

    public Instant getRenewsAt() {
        return renewsAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
