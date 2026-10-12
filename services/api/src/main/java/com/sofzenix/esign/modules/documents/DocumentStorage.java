package com.sofzenix.esign.modules.documents;

import java.io.InputStream;
import java.util.UUID;

public interface DocumentStorage {

    StoredDocument store(UUID organizationId, String originalFileName, InputStream inputStream);

    InputStream load(String storageKey);

    StoredDocument storeWithKey(String storageKey, InputStream inputStream);
}

