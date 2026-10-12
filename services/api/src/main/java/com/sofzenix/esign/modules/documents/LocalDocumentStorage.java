package com.sofzenix.esign.modules.documents;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import com.sofzenix.esign.config.DocumentStorageProperties;

import org.springframework.stereotype.Component;

@Component
public class LocalDocumentStorage implements DocumentStorage {

    private final DocumentStorageProperties properties;

    public LocalDocumentStorage(DocumentStorageProperties properties) {
        this.properties = properties;
    }

    @Override
    public StoredDocument store(UUID organizationId, String originalFileName, InputStream inputStream) {
        try {
            String safeName = originalFileName == null ? "document" : Path.of(originalFileName).getFileName().toString();
            String storageKey = organizationId + "/" + UUID.randomUUID() + "-" + safeName;
            Path target = properties.localRoot().resolve(storageKey).normalize();
            if (!target.startsWith(properties.localRoot().normalize())) {
                throw new DocumentStorageException("Invalid document storage path", null);
            }

            Files.createDirectories(target.getParent());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long sizeBytes;
            try (DigestInputStream digestInputStream = new DigestInputStream(inputStream, digest)) {
                sizeBytes = Files.copy(digestInputStream, target);
            }

            String checksum = HexFormat.of().formatHex(digest.digest());
            return new StoredDocument(storageKey, checksum, sizeBytes);
        } catch (Exception ex) {
            throw new DocumentStorageException("Unable to store document", ex);
        }
    }

    @Override
    public InputStream load(String storageKey) {
        try {
            Path target = properties.localRoot().resolve(storageKey).normalize();
            if (!target.startsWith(properties.localRoot().normalize()) || !Files.exists(target)) {
                throw new DocumentNotFoundException();
            }
            return Files.newInputStream(target);
        } catch (DocumentNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DocumentStorageException("Unable to load document", ex);
        }
    }

    @Override
    public StoredDocument storeWithKey(String storageKey, InputStream inputStream) {
        try {
            Path target = properties.localRoot().resolve(storageKey).normalize();
            if (!target.startsWith(properties.localRoot().normalize())) {
                throw new DocumentStorageException("Invalid document storage path", null);
            }
            Files.createDirectories(target.getParent());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long sizeBytes;
            try (DigestInputStream digestInputStream = new DigestInputStream(inputStream, digest)) {
                sizeBytes = Files.copy(digestInputStream, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            String checksum = HexFormat.of().formatHex(digest.digest());
            return new StoredDocument(storageKey, checksum, sizeBytes);
        } catch (Exception ex) {
            throw new DocumentStorageException("Unable to store document version", ex);
        }
    }
}

