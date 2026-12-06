package com.sofzenix.esign.modules.billing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingInvoiceRepository extends JpaRepository<BillingInvoiceRecord, UUID> {
    List<BillingInvoiceRecord> findByOrganization_IdOrderByIssuedAtDesc(UUID organizationId);
}
