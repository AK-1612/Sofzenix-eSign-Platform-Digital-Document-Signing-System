package com.sofzenix.esign.modules.documents;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersionRecord, UUID> {

    List<DocumentVersionRecord> findByDocument_IdOrderByVersionNumberDesc(UUID documentId);
}
