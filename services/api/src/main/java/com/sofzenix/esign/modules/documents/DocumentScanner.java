package com.sofzenix.esign.modules.documents;

import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Component;

@Component
public class DocumentScanner {

    private static final String EICAR_SIGNATURE = "X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*";

    public void scan(String fileName, byte[] content) {
        if (content == null || content.length == 0) {
            throw new DocumentStorageException("Uploaded document is empty", null);
        }
        String sample = new String(content, 0, Math.min(content.length, 4096), StandardCharsets.US_ASCII);
        if (sample.contains(EICAR_SIGNATURE)) {
            throw new DocumentStorageException("Virus scan rejected file: " + fileName, null);
        }
    }
}
