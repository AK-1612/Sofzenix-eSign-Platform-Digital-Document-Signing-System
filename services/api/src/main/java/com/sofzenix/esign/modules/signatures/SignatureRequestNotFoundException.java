package com.sofzenix.esign.modules.signatures;

public class SignatureRequestNotFoundException extends RuntimeException {

    public SignatureRequestNotFoundException() {
        super("Signature request not found");
    }
}
