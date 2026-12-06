package com.sofzenix.esign.modules.billing;

import java.util.List;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping("/subscriptions")
    public List<SubscriptionPlan> getPlans() {
        return billingService.listPlans();
    }

    @GetMapping("/my-plan")
    public CurrentSubscription getMySubscription(@AuthenticationPrincipal AuthenticatedUser actor) {
        return billingService.getSubscription(actor);
    }

    @PostMapping("/checkout")
    public CheckoutResponse checkout(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody CheckoutRequest payload) {
        return billingService.switchPlan(actor, payload.planId());
    }

    public record SubscriptionPlan(String id, String name, double priceMonthly, String features) {}
    public record Invoice(String invoiceNumber, String date, String amount, String status) {}
    public record CurrentSubscription(String planId, String planName, String status, int documentsUsed, int documentQuota, String renewsAt, List<Invoice> invoices) {}
    public record CheckoutRequest(@NotBlank String planId, String paymentGateway) {}
    public record CheckoutResponse(boolean success, String message, String checkoutUrl, CurrentSubscription subscription) {}
}
