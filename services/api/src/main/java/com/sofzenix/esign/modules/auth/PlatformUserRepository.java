package com.sofzenix.esign.modules.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformUserRepository extends JpaRepository<PlatformUser, UUID> {

    boolean existsByEmail(String email);

    Optional<PlatformUser> findByEmail(String email);

    List<PlatformUser> findByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);
}
