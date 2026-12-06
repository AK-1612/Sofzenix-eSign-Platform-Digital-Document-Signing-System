package com.sofzenix.esign.modules.billing;

import java.time.Instant;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.Organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "billing_invoices")
public class BillingInvoiceRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(nullable = false, unique = true, length = 60)
    private String invoiceNumber;

    @Column(nullable = false, length = 40)
    private String planId;

    @Column(nullable = false)
    private int amountCents;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(nullable = false)
    private Instant issuedAt;

    protected BillingInvoiceRecord() {
    }

    public BillingInvoiceRecord(Organization organization, String invoiceNumber, String planId, int amountCents) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.invoiceNumber = invoiceNumber;
        this.planId = planId;
        this.amountCents = amountCents;
        this.status = "PAID";
        this.issuedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public String getPlanId() {
        return planId;
    }

    public int getAmountCents() {
        return amountCents;
    }

    public String getStatus() {
        return status;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }
}
