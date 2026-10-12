package com.sofzenix.esign.modules.templates;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateRepository extends JpaRepository<TemplateRecord, UUID> {

    List<TemplateRecord> findByOrganization_IdAndStatusOrderByCreatedAtDesc(UUID organizationId, TemplateStatus status);
}
