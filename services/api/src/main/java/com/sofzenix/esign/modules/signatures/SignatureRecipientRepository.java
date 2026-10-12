package com.sofzenix.esign.modules.signatures;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SignatureRecipientRepository extends JpaRepository<SignatureRecipientRecord, UUID> {

    List<SignatureRecipientRecord> findByRequest_IdOrderBySigningOrderAsc(UUID requestId);
}
