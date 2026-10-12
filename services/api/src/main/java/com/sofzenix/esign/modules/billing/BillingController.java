package com.sofzenix.esign.modules.billing;

import java.util.List;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    @GetMapping("/subscriptions")
    public List<SubscriptionPlan> getPlans() {
        return List.of(
                new SubscriptionPlan("FREE", "Free Tier", 0, "5 documents/month, Basic eSign, Audit trail"),
                new SubscriptionPlan("BUSINESS_PRO", "Business Pro", 29, "500 documents/month, Bulk send, Aadhaar eSign, API Access"),
                new SubscriptionPlan("ENTERPRISE", "Enterprise", 99, "Unlimited documents, Custom Webhooks, SSO/MFA, Dedicated Support")
        );
    }

    @GetMapping("/my-plan")
    public CurrentSubscription getMySubscription(@AuthenticationPrincipal AuthenticatedUser actor) {
        return new CurrentSubscription(
                "BUSINESS_PRO",
                "Business Pro Plan",
                "ACTIVE",
                42,
                500,
                "2026-08-31T23:59:59Z",
                List.of(
                        new Invoice("INV-2026-001", "2026-07-01", "$29.00", "PAID"),
                        new Invoice("INV-2026-002", "2026-08-01", "$29.00", "PAID")
                )
        );
    }

    @PostMapping("/checkout")
    public CheckoutResponse checkout(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @RequestBody CheckoutRequest payload) {
        return new CheckoutResponse(true, "Mock Razorpay/Stripe checkout session initialized for " + payload.planId(), "https://checkout.stripe.com/pay/mock_session");
    }

    public record SubscriptionPlan(String id, String name, double priceMonthly, String features) {}
    public record Invoice(String invoiceNumber, String date, String amount, String status) {}
    public record CurrentSubscription(String planId, String planName, String status, int documentsUsed, int documentQuota, String renewsAt, List<Invoice> invoices) {}
    public record CheckoutRequest(String planId, String paymentGateway) {}
    public record CheckoutResponse(boolean success, String message, String checkoutUrl) {}
}
