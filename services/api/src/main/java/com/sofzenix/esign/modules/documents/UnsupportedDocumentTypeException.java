package com.sofzenix.esign.modules.documents;

public class UnsupportedDocumentTypeException extends RuntimeException {

    public UnsupportedDocumentTypeException(String contentType) {
        super("Unsupported document type: " + contentType);
    }
}
