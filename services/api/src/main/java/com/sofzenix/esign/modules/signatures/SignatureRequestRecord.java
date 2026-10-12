package com.sofzenix.esign.modules.signatures;

import java.time.Instant;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.Organization;
import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.documents.DocumentRecord;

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
@Table(name = "signature_requests")
public class SignatureRequestRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private DocumentRecord document;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private PlatformUser createdBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private SigningMode signingMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private SignatureRequestStatus status;

    private Instant expiresAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected SignatureRequestRecord() {
    }

    public SignatureRequestRecord(
            Organization organization,
            DocumentRecord document,
            PlatformUser createdBy,
            SigningMode signingMode,
            Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.document = document;
        this.createdBy = createdBy;
        this.signingMode = signingMode;
        this.status = SignatureRequestStatus.DRAFT;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public DocumentRecord getDocument() {
        return document;
    }

    public PlatformUser getCreatedBy() {
        return createdBy;
    }

    public SigningMode getSigningMode() {
        return signingMode;
    }

    public SignatureRequestStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markPartiallySigned() {
        if (status != SignatureRequestStatus.REJECTED && status != SignatureRequestStatus.COMPLETED) {
            status = SignatureRequestStatus.PARTIALLY_SIGNED;
        }
    }

    public void markCompleted() {
        status = SignatureRequestStatus.COMPLETED;
    }

    public void markRejected() {
        status = SignatureRequestStatus.REJECTED;
    }

    public void markExpired() {
        if (status != SignatureRequestStatus.COMPLETED && status != SignatureRequestStatus.REJECTED) {
            status = SignatureRequestStatus.EXPIRED;
        }
    }
}
