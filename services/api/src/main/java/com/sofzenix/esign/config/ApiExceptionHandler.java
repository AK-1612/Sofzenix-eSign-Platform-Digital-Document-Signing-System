package com.sofzenix.esign.config;

import java.time.Instant;
import java.util.Map;

import com.sofzenix.esign.modules.auth.DuplicateEmailException;
import com.sofzenix.esign.modules.auth.InvalidCredentialsException;
import com.sofzenix.esign.modules.audit.AuditResourceNotFoundException;
import com.sofzenix.esign.modules.documents.DocumentStorageException;
import com.sofzenix.esign.modules.documents.DocumentNotFoundException;
import com.sofzenix.esign.modules.documents.UnsupportedDocumentTypeException;
import com.sofzenix.esign.modules.signatures.DocumentNotAvailableForSigningException;
import com.sofzenix.esign.modules.signatures.InvalidSignatureWorkflowException;
import com.sofzenix.esign.modules.signatures.SignatureRequestNotFoundException;
import com.sofzenix.esign.modules.signatures.SigningSessionNotFoundException;
import com.sofzenix.esign.modules.templates.TemplateNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(DuplicateEmailException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> duplicateEmail(DuplicateEmailException ex) {
        return error("duplicate_email", ex.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, Object> invalidCredentials(InvalidCredentialsException ex) {
        return error("invalid_credentials", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> validationFailed(MethodArgumentNotValidException ex) {
        return error("validation_failed", "Request validation failed");
    }

    @ExceptionHandler(UnsupportedDocumentTypeException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public Map<String, Object> unsupportedDocumentType(UnsupportedDocumentTypeException ex) {
        return error("unsupported_document_type", ex.getMessage());
    }

    @ExceptionHandler(DocumentStorageException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, Object> documentStorage(DocumentStorageException ex) {
        return error("document_storage_failed", ex.getMessage());
    }

    @ExceptionHandler(DocumentNotAvailableForSigningException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> documentNotAvailable(DocumentNotAvailableForSigningException ex) {
        return error("document_not_available_for_signing", ex.getMessage());
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> documentNotFound(DocumentNotFoundException ex) {
        return error("document_not_found", ex.getMessage());
    }

    @ExceptionHandler(InvalidSignatureWorkflowException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> invalidSignatureWorkflow(InvalidSignatureWorkflowException ex) {
        return error("invalid_signature_workflow", ex.getMessage());
    }

    @ExceptionHandler(SigningSessionNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> signingSessionNotFound(SigningSessionNotFoundException ex) {
        return error("signing_session_not_found", ex.getMessage());
    }

    @ExceptionHandler(SignatureRequestNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> signatureRequestNotFound(SignatureRequestNotFoundException ex) {
        return error("signature_request_not_found", ex.getMessage());
    }

    @ExceptionHandler(AuditResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> auditResourceNotFound(AuditResourceNotFoundException ex) {
        return error("audit_resource_not_found", ex.getMessage());
    }

    @ExceptionHandler(TemplateNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> templateNotFound(TemplateNotFoundException ex) {
        return error("template_not_found", ex.getMessage());
    }

    private Map<String, Object> error(String code, String message) {
        return Map.of(
                "code", code,
                "message", message,
                "timestamp", Instant.now().toString());
    }
}
