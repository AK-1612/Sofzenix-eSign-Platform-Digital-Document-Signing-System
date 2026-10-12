package com.sofzenix.esign.modules.signatures;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "signing_session_tokens")
public class SigningSessionTokenRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_id", nullable = false)
    private SignatureRecipientRecord recipient;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    private Instant expiresAt;

    private Instant usedAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected SigningSessionTokenRecord() {
    }

    public SigningSessionTokenRecord(SignatureRecipientRecord recipient, String tokenHash, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.recipient = recipient;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public SignatureRecipientRecord getRecipient() {
        return recipient;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public void markUsed() {
        usedAt = Instant.now();
    }
}
