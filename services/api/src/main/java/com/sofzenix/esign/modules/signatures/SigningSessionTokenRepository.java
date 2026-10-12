package com.sofzenix.esign.modules.signatures;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SigningSessionTokenRepository extends JpaRepository<SigningSessionTokenRecord, UUID> {

    Optional<SigningSessionTokenRecord> findByTokenHash(String tokenHash);
}
