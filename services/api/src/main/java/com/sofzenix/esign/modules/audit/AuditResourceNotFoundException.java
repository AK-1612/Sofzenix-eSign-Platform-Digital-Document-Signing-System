package com.sofzenix.esign.modules.audit;

public class AuditResourceNotFoundException extends RuntimeException {

    public AuditResourceNotFoundException() {
        super("Audit resource was not found for the authenticated organization");
    }
}
