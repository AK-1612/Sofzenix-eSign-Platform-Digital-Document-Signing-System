package com.sofzenix.esign.modules.webhooks;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ApiKeyRepository extends JpaRepository<ApiKeyRecord, UUID> {

    List<ApiKeyRecord> findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(UUID organizationId);

    Optional<ApiKeyRecord> findByKeyHash(String keyHash);

    @Query("select k from ApiKeyRecord k join fetch k.organization join fetch k.createdBy where k.keyHash = :keyHash and k.active = true")
    Optional<ApiKeyRecord> findActiveByKeyHashWithRelations(String keyHash);
}
