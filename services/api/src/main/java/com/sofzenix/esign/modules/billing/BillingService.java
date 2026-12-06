package com.sofzenix.esign.modules.billing;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.Organization;
import com.sofzenix.esign.modules.auth.OrganizationRepository;
import com.sofzenix.esign.modules.billing.BillingController.CheckoutResponse;
import com.sofzenix.esign.modules.billing.BillingController.CurrentSubscription;
import com.sofzenix.esign.modules.billing.BillingController.Invoice;
import com.sofzenix.esign.modules.billing.BillingController.SubscriptionPlan;
import com.sofzenix.esign.modules.documents.DocumentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BillingService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private record PlanDefinition(String id, String name, int priceMonthlyDollars, int documentQuota, String features) {}

    private static final Map<String, PlanDefinition> PLANS = Map.of(
            "FREE", new PlanDefinition("FREE", "Free Tier", 0, 5, "5 documents/month, Basic eSign, Audit trail"),
            "BUSINESS_PRO", new PlanDefinition("BUSINESS_PRO", "Business Pro", 29, 500, "500 documents/month, Bulk send, Aadhaar eSign, API Access"),
            "ENTERPRISE", new PlanDefinition("ENTERPRISE", "Enterprise", 99, 100_000, "Unlimited documents, Custom Webhooks, SSO/MFA, Dedicated Support")
    );

    private final OrganizationSubscriptionRepository subscriptionRepository;
    private final BillingInvoiceRepository invoiceRepository;
    private final OrganizationRepository organizationRepository;
    private final DocumentRepository documentRepository;

    public BillingService(
            OrganizationSubscriptionRepository subscriptionRepository,
            BillingInvoiceRepository invoiceRepository,
            OrganizationRepository organizationRepository,
            DocumentRepository documentRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.invoiceRepository = invoiceRepository;
        this.organizationRepository = organizationRepository;
        this.documentRepository = documentRepository;
    }

    public List<SubscriptionPlan> listPlans() {
        return List.of("FREE", "BUSINESS_PRO", "ENTERPRISE").stream()
                .map(PLANS::get)
                .map(p -> new SubscriptionPlan(p.id(), p.name(), p.priceMonthlyDollars(), p.features()))
                .toList();
    }

    @Transactional
    public CurrentSubscription getSubscription(AuthenticatedUser actor) {
        OrganizationSubscriptionRecord sub = subscriptionRepository.findByOrganization_Id(actor.organizationId())
                .orElseGet(() -> {
                    Organization org = organizationRepository.findById(actor.organizationId())
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
                    return subscriptionRepository.save(new OrganizationSubscriptionRecord(org, "FREE"));
                });

        return toSummary(sub, actor.organizationId());
    }

    @Transactional
    public CheckoutResponse switchPlan(AuthenticatedUser actor, String rawPlanId) {
        String planId = rawPlanId == null ? "" : rawPlanId.trim().toUpperCase(Locale.ROOT);
        PlanDefinition plan = PLANS.get(planId);
        if (plan == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown subscription plan: " + rawPlanId);
        }

        Organization org = organizationRepository.findById(actor.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));

        OrganizationSubscriptionRecord sub = subscriptionRepository.findByOrganization_Id(actor.organizationId())
                .orElseGet(() -> new OrganizationSubscriptionRecord(org, plan.id()));
        sub.switchPlan(plan.id());
        subscriptionRepository.save(sub);

        String invoiceNumber = "INV-" + DATE_FMT.format(sub.getUpdatedAt()).replace("-", "")
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        invoiceRepository.save(new BillingInvoiceRecord(org, invoiceNumber, plan.id(), plan.priceMonthlyDollars() * 100));

        CurrentSubscription updated = toSummary(sub, actor.organizationId());
        return new CheckoutResponse(
                true,
                "Switched organization to " + plan.name() + ".",
                null,
                updated);
    }

    private CurrentSubscription toSummary(OrganizationSubscriptionRecord sub, UUID organizationId) {
        PlanDefinition plan = PLANS.getOrDefault(sub.getPlanId(), PLANS.get("FREE"));
        int documentsUsed = (int) documentRepository.countByOrganization_Id(organizationId);
        List<Invoice> invoices = invoiceRepository.findByOrganization_IdOrderByIssuedAtDesc(organizationId)
                .stream()
                .map(inv -> new Invoice(
                        inv.getInvoiceNumber(),
                        DATE_FMT.format(inv.getIssuedAt()),
                        String.format(Locale.US, "$%.2f", inv.getAmountCents() / 100.0),
                        inv.getStatus()))
                .toList();

        return new CurrentSubscription(
                plan.id(),
                plan.name(),
                sub.getStatus(),
                documentsUsed,
                plan.documentQuota(),
                sub.getRenewsAt().toString(),
                invoices);
    }
}
