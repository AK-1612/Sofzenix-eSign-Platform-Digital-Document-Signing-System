package com.sofzenix.esign.modules.signatures;

public class DocumentNotAvailableForSigningException extends RuntimeException {

    public DocumentNotAvailableForSigningException() {
        super("Document was not found for the authenticated organization");
    }
}
