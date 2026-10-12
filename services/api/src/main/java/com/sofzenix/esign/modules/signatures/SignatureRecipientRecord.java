package com.sofzenix.esign.modules.signatures;

import java.time.Instant;
import java.util.UUID;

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
@Table(name = "signature_recipients")
public class SignatureRecipientRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    private SignatureRequestRecord request;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 320)
    private String email;

    @Column(nullable = false)
    private int signingOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private SignatureRecipientStatus status;

    private Instant signedAt;

    @Column(columnDefinition = "text")
    private String comment;

    protected SignatureRecipientRecord() {
    }

    public SignatureRecipientRecord(SignatureRequestRecord request, String name, String email, int signingOrder) {
        this.id = UUID.randomUUID();
        this.request = request;
        this.name = name;
        this.email = email.toLowerCase();
        this.signingOrder = signingOrder;
        this.status = SignatureRecipientStatus.PENDING;
    }

    public UUID getId() {
        return id;
    }

    public SignatureRequestRecord getRequest() {
        return request;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public int getSigningOrder() {
        return signingOrder;
    }

    public SignatureRecipientStatus getStatus() {
        return status;
    }

    public Instant getSignedAt() {
        return signedAt;
    }

    public String getComment() {
        return comment;
    }

    public void markViewed() {
        if (status == SignatureRecipientStatus.PENDING) {
            status = SignatureRecipientStatus.VIEWED;
        }
    }

    public void markSigned(String comment) {
        status = SignatureRecipientStatus.SIGNED;
        signedAt = Instant.now();
        this.comment = comment;
    }

    public void markRejected(String comment) {
        status = SignatureRecipientStatus.REJECTED;
        this.comment = comment;
    }
}
