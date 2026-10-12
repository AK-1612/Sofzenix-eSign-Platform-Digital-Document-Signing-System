package com.sofzenix.esign.modules.webhooks;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiKeyRepository extends JpaRepository<ApiKeyRecord, UUID> {

    List<ApiKeyRecord> findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(UUID organizationId);

    Optional<ApiKeyRecord> findByKeyHash(String keyHash);
}
