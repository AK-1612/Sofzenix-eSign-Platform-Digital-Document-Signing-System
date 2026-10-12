package com.sofzenix.esign.modules.webhooks;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookSubscriptionRepository extends JpaRepository<WebhookSubscriptionRecord, UUID> {

    List<WebhookSubscriptionRecord> findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(UUID organizationId);
}
