package com.sofzenix.esign.modules.documents;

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
@Table(name = "documents")
public class DocumentRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private PlatformUser owner;

    @Column(nullable = false, length = 500)
    private String fileName;

    @Column(nullable = false, length = 120)
    private String contentType;

    @Column(nullable = false, length = 900)
    private String storageKey;

    @Column(nullable = false, length = 64)
    private String checksumSha256;

    @Column(nullable = false)
    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private DocumentStatus status;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false)
    private Instant uploadedAt;

    protected DocumentRecord() {
    }

    public DocumentRecord(
            Organization organization,
            PlatformUser owner,
            String fileName,
            String contentType,
            String storageKey,
            String checksumSha256,
            long sizeBytes) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.owner = owner;
        this.fileName = fileName;
        this.contentType = contentType;
        this.storageKey = storageKey;
        this.checksumSha256 = checksumSha256;
        this.sizeBytes = sizeBytes;
        this.status = DocumentStatus.DRAFT;
        this.version = 1;
        this.uploadedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public PlatformUser getOwner() {
        return owner;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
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

    public DocumentStatus getStatus() {
        return status;
    }

    public int getVersion() {
        return version;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public void markPendingSignatures() {
        status = DocumentStatus.PENDING_SIGNATURES;
    }

    public void markCompleted() {
        status = DocumentStatus.COMPLETED;
    }

    public void updateChecksumAndSize(String checksumSha256, long sizeBytes) {
        this.checksumSha256 = checksumSha256;
        this.sizeBytes = sizeBytes;
        this.version++;
    }

    public void updateVersion(String storageKey, String checksumSha256, long sizeBytes, String fileName, String contentType) {
        this.storageKey = storageKey;
        this.checksumSha256 = checksumSha256;
        this.sizeBytes = sizeBytes;
        this.fileName = fileName;
        this.contentType = contentType;
        this.version++;
    }

    public void archive() {

        status = DocumentStatus.ARCHIVED;
    }

    public void delete() {
        status = DocumentStatus.DELETED;
    }
}
