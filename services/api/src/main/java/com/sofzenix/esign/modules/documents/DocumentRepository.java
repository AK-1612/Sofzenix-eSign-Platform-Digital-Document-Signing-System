package com.sofzenix.esign.modules.documents;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DocumentRepository extends JpaRepository<DocumentRecord, UUID> {

    List<DocumentRecord> findByOrganization_IdOrderByUploadedAtDesc(UUID organizationId);

    List<DocumentRecord> findByOrganization_IdAndFileNameContainingIgnoreCaseOrderByUploadedAtDesc(UUID organizationId, String query);

    long countByOrganization_Id(UUID organizationId);

    long countByOrganization_IdAndStatus(UUID organizationId, DocumentStatus status);

    long countByOrganization_IdAndUploadedAtBetween(UUID organizationId, Instant start, Instant end);

    @Query("select coalesce(sum(document.sizeBytes), 0) from DocumentRecord document where document.organization.id = :organizationId")
    long sumSizeBytesByOrganizationId(UUID organizationId);
}
