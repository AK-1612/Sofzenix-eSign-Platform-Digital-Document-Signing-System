package com.sofzenix.esign.modules.billing;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationSubscriptionRepository extends JpaRepository<OrganizationSubscriptionRecord, UUID> {
    Optional<OrganizationSubscriptionRecord> findByOrganization_Id(UUID organizationId);
}
