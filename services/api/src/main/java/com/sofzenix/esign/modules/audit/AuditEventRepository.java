package com.sofzenix.esign.modules.audit;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEventRecord, UUID> {

    Optional<AuditEventRecord> findTopByOrderByCreatedAtDesc();

    List<AuditEventRecord> findByResourceTypeAndResourceIdOrderByCreatedAtAsc(String resourceType, UUID resourceId);

    List<AuditEventRecord> findTop5ByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);

    List<AuditEventRecord> findTop50ByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);

    long countByOrganization_Id(UUID organizationId);
}
