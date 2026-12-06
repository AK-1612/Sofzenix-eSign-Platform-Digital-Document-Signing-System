package com.sofzenix.esign.modules.admin;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminBannerRepository extends JpaRepository<AdminBannerRecord, UUID> {

    List<AdminBannerRecord> findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(UUID organizationId);

    List<AdminBannerRecord> findByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);
}
