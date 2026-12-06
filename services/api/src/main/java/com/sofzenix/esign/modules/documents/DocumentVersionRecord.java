package com.sofzenix.esign.modules.documents;

import java.time.Instant;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.PlatformUser;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "document_versions")
public class DocumentVersionRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private DocumentRecord document;

    @Column(nullable = false)
    private int versionNumber;

    @Column(nullable = false, length = 900)
    private String storageKey;

    @Column(nullable = false, length = 64)
    private String checksumSha256;

    @Column(nullable = false)
    private long sizeBytes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private PlatformUser uploadedBy;

    @Column(nullable = false)
    private Instant createdAt;

    protected DocumentVersionRecord() {
    }

    public DocumentVersionRecord(
            DocumentRecord document,
            int versionNumber,
            String storageKey,
            String checksumSha256,
            long sizeBytes,
            PlatformUser uploadedBy) {
        this.id = UUID.randomUUID();
        this.document = document;
        this.versionNumber = versionNumber;
        this.storageKey = storageKey;
        this.checksumSha256 = checksumSha256;
        this.sizeBytes = sizeBytes;
        this.uploadedBy = uploadedBy;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getChecksumSha256() {
        return checksumSha256;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public PlatformUser getUploadedBy() {
        return uploadedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
