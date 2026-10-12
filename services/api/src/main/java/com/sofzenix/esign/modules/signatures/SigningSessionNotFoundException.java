package com.sofzenix.esign.modules.signatures;

public class SigningSessionNotFoundException extends RuntimeException {

    public SigningSessionNotFoundException() {
        super("Signing session was not found or is no longer available");
    }
}
