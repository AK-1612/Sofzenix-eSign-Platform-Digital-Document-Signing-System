"use client";

import { useEffect, useState } from "react";
import AppShell from "../../components/AppShell";
import { Check, CreditCard } from "lucide-react";
import { checkoutPlan, fetchMySubscription, SubscriptionSummary } from "../../lib/api";
import { getAccessToken } from "../../lib/session";

export default function BillingPage() {
  const [token, setToken] = useState<string | null>(null);
  const [subscription, setSubscription] = useState<SubscriptionSummary | null>(null);
  const [checkoutStatus, setCheckoutStatus] = useState("Loading subscription...");
  const [busyPlan, setBusyPlan] = useState<string | null>(null);

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setCheckoutStatus("Sign in to manage billing.");
      return;
    }
    fetchMySubscription(accessToken)
      .then((data) => {
        setSubscription(data);
        setCheckoutStatus("");
      })
      .catch(() => setCheckoutStatus("Unable to load billing details."));
  }, []);

  async function handleUpgrade(planId: string) {
    if (!token) {
      setCheckoutStatus("Sign in to change your subscription plan.");
      return;
    }
    setBusyPlan(planId);
    setCheckoutStatus(`Updating subscription to ${planId}...`);
    try {
      const res = await checkoutPlan(token, planId);
      if (res.subscription) {
        setSubscription(res.subscription);
      } else {
        const refreshed = await fetchMySubscription(token);
        setSubscription(refreshed);
      }
      setCheckoutStatus(res.message);
    } catch {
      setCheckoutStatus("Failed to update subscription plan.");
    } finally {
      setBusyPlan(null);
    }
  }

  const quota = subscription?.documentQuota ?? 5;
  const used = subscription?.documentsUsed ?? 0;
  const usedPct = quota > 0 ? Math.min((used / quota) * 100, 100) : 0;
  const currentPlanId = subscription?.planId ?? "FREE";

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Billing</p>
            <h1>Subscription &amp; Billing</h1>
          </div>
          <div className="topbar-actions">
            <CreditCard size={20} color="var(--muted)" />
          </div>
        </header>

        {checkoutStatus && <p className="status-line">{checkoutStatus}</p>}

        {/* Current plan quota */}
        <div className="content-grid" style={{ marginBottom: 14 }}>
          <div className="panel">
            <div className="panel-header">
              <h2>Current Plan</h2>
              <span className="status-badge status-active">{subscription?.status ?? "ACTIVE"}</span>
            </div>
            <p style={{ fontSize: 22, fontWeight: 800, marginBottom: 16 }}>
              {subscription?.planName ?? "Free Tier"}
            </p>
            <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, color: "var(--muted)", marginBottom: 6 }}>
              <span>Document quota used</span>
              <span>
                <strong style={{ color: "var(--ink)" }}>{used}</strong> / {quota >= 100000 ? "Unlimited" : quota}
              </span>
            </div>
            <div className="progress-bar">
              <div className="progress-fill" style={{ width: `${usedPct}%` }} />
            </div>
            <p style={{ fontSize: 13, color: "var(--muted)", marginTop: 10 }}>
              {subscription?.renewsAt
                ? `Auto-renews on ${new Date(subscription.renewsAt).toLocaleDateString()}.`
                : "Monthly billing cycle."}
            </p>
          </div>

          {/* Billing history */}
          <div className="panel">
            <div className="panel-header">
              <h2>Billing History</h2>
              <span className="pill">{subscription?.invoices.length ?? 0}</span>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Invoice #</th>
                    <th>Date</th>
                    <th>Amount</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {subscription?.invoices.map((inv) => (
                    <tr key={inv.invoiceNumber}>
                      <td><strong>{inv.invoiceNumber}</strong></td>
                      <td>{inv.date}</td>
                      <td>{inv.amount}</td>
                      <td><span className="status-badge status-completed">{inv.status}</span></td>
                    </tr>
                  ))}
                  {!subscription?.invoices.length && <tr><td colSpan={4}>No invoices yet.</td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        {/* Pricing cards */}
        <div className="panel">
          <div className="panel-header" style={{ marginBottom: 18 }}>
            <h2>Available Plans</h2>
          </div>
          <div className="pricing-grid">
            {/* Free */}
            <div className="pricing-card">
              <h4>Free Plan</h4>
              <div className="price">$0<span>/month</span></div>
              <ul className="feature-list">
                <li><Check size={15} /> 5 documents / month</li>
                <li><Check size={15} /> Standard eSignature</li>
                <li><Check size={15} /> Audit Trail logging</li>
              </ul>
              <button
                type="button"
                className="text-button"
                style={{ width: "100%", justifyContent: "center" }}
                disabled={busyPlan !== null || currentPlanId === "FREE"}
                onClick={() => handleUpgrade("FREE")}
              >
                {currentPlanId === "FREE" ? "Active Plan" : busyPlan === "FREE" ? "Switching..." : "Switch to Free"}
              </button>
            </div>

            {/* Business Pro */}
            <div className="pricing-card featured">
              <div className="popular-badge">POPULAR</div>
              <h4>Business Pro</h4>
              <div className="price">$29<span>/month</span></div>
              <ul className="feature-list">
                <li><Check size={15} /> 500 documents / month</li>
                <li><Check size={15} /> Aadhaar eSign &amp; Digital Certificates</li>
                <li><Check size={15} /> Reusable Agreement Templates</li>
                <li><Check size={15} /> REST API &amp; Webhooks Access</li>
              </ul>
              <button
                type="button"
                className="panel-action"
                style={{ width: "100%", justifyContent: "center", background: "var(--accent)", borderColor: "var(--accent)", color: "#fff" }}
                disabled={busyPlan !== null || currentPlanId === "BUSINESS_PRO"}
                onClick={() => handleUpgrade("BUSINESS_PRO")}
              >
                {currentPlanId === "BUSINESS_PRO" ? "Active Plan" : busyPlan === "BUSINESS_PRO" ? "Switching..." : "Upgrade to Business Pro"}
              </button>
            </div>

            {/* Enterprise */}
            <div className="pricing-card">
              <h4>Enterprise</h4>
              <div className="price">$99<span>/month</span></div>
              <ul className="feature-list">
                <li><Check size={15} /> Unlimited documents</li>
                <li><Check size={15} /> Dedicated Storage &amp; S3/Azure Hook</li>
                <li><Check size={15} /> Custom Webhooks &amp; Developer SDK</li>
                <li><Check size={15} /> 99.9% SLA &amp; 24/7 Support</li>
              </ul>
              <button
                type="button"
                className="text-button"
                style={{ width: "100%", justifyContent: "center" }}
                disabled={busyPlan !== null || currentPlanId === "ENTERPRISE"}
                onClick={() => handleUpgrade("ENTERPRISE")}
              >
                {currentPlanId === "ENTERPRISE" ? "Active Plan" : busyPlan === "ENTERPRISE" ? "Switching..." : "Upgrade to Enterprise"}
              </button>
            </div>
          </div>
        </div>
      </section>
    </AppShell>
  );
}
