package com.sofzenix.esign.modules.documents;

public record StoredDocument(
        String storageKey,
        String checksumSha256,
        long sizeBytes) {
}
