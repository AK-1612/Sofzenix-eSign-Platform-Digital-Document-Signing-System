package com.sofzenix.esign.modules.documents;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import com.sofzenix.esign.config.DocumentStorageProperties;

import org.springframework.stereotype.Component;

@Component
public class LocalDocumentStorage implements DocumentStorage {

    private final DocumentStorageProperties properties;
    private final AesEncryptionService encryptionService;

    public LocalDocumentStorage(
            DocumentStorageProperties properties,
            AesEncryptionService encryptionService) {
        this.properties = properties;
        this.encryptionService = encryptionService;
    }

    @Override
    public StoredDocument store(UUID organizationId, String originalFileName, InputStream inputStream) {
        try {
            String safeName = originalFileName == null ? "document" : Path.of(originalFileName).getFileName().toString();
            String storageKey = organizationId + "/" + UUID.randomUUID() + "-" + safeName;
            return writeEncrypted(storageKey, inputStream, false);
        } catch (DocumentStorageException ex) {
            throw ex;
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
            byte[] storedBytes = Files.readAllBytes(target);
            byte[] plaintext = encryptionService.decryptIfEncrypted(storedBytes);
            return new ByteArrayInputStream(plaintext);
        } catch (DocumentNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DocumentStorageException("Unable to load document", ex);
        }
    }

    @Override
    public StoredDocument storeWithKey(String storageKey, InputStream inputStream) {
        try {
            return writeEncrypted(storageKey, inputStream, true);
        } catch (DocumentStorageException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DocumentStorageException("Unable to store document version", ex);
        }
    }

    private StoredDocument writeEncrypted(String storageKey, InputStream inputStream, boolean replaceExisting) throws Exception {
        Path target = properties.localRoot().resolve(storageKey).normalize();
        if (!target.startsWith(properties.localRoot().normalize())) {
            throw new DocumentStorageException("Invalid document storage path", null);
        }
        Files.createDirectories(target.getParent());

        byte[] plaintext = inputStream.readAllBytes();
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String checksum = HexFormat.of().formatHex(digest.digest(plaintext));
        byte[] encrypted = encryptionService.encrypt(plaintext);

        if (replaceExisting) {
            Files.write(target, encrypted);
        } else {
            Files.copy(new ByteArrayInputStream(encrypted), target, StandardCopyOption.REPLACE_EXISTING);
        }
        return new StoredDocument(storageKey, checksum, plaintext.length);
    }
}
