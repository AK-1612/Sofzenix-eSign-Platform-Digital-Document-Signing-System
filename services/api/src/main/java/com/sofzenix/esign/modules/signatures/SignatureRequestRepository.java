package com.sofzenix.esign.modules.signatures;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SignatureRequestRepository extends JpaRepository<SignatureRequestRecord, UUID> {

    List<SignatureRequestRecord> findByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);

    long countByOrganization_IdAndStatus(UUID organizationId, SignatureRequestStatus status);

    long countByOrganization_IdAndStatusAndCreatedAtBetween(
            UUID organizationId, SignatureRequestStatus status, Instant start, Instant end);
}
