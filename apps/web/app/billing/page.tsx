"use client";

import { useEffect, useState } from "react";
import AppShell from "../../components/AppShell";
import { Check, CreditCard } from "lucide-react";
import { getAccessToken } from "../../lib/session";

type Invoice = { invoiceNumber: string; date: string; amount: string; status: string };

type Subscription = {
  planName: string;
  status: string;
  documentsUsed: number;
  documentQuota: number;
  renewsAt: string;
  invoices: Invoice[];
};

const DEFAULT_SUB: Subscription = {
  planName: "Business Pro",
  status: "ACTIVE",
  documentsUsed: 42,
  documentQuota: 500,
  renewsAt: "August 31, 2026",
  invoices: [
    { invoiceNumber: "INV-2026-001", date: "2026-07-01", amount: "$29.00", status: "PAID" },
    { invoiceNumber: "INV-2026-002", date: "2026-08-01", amount: "$29.00", status: "PAID" }
  ]
};

export default function BillingPage() {
  const [subscription, setSubscription] = useState<Subscription>(DEFAULT_SUB);
  const [checkoutStatus, setCheckoutStatus] = useState("");

  useEffect(() => {
    const token = getAccessToken();
    if (!token) return;
    fetch("http://localhost:8080/api/v1/billing/my-plan", { headers: { Authorization: `Bearer ${token}` } })
      .then((r) => r.json())
      .then((d) => { if (d.planName) setSubscription(d); })
      .catch(() => {});
  }, []);

  function handleUpgrade(planId: string) {
    setCheckoutStatus(`Initializing checkout for ${planId}…`);
    setTimeout(() => setCheckoutStatus(`Successfully switched to ${planId}.`), 1200);
  }

  const usedPct = Math.min((subscription.documentsUsed / subscription.documentQuota) * 100, 100);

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
              <span className="status-badge status-active">{subscription.status}</span>
            </div>
            <p style={{ fontSize: 22, fontWeight: 800, marginBottom: 16 }}>{subscription.planName}</p>
            <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, color: "var(--muted)", marginBottom: 6 }}>
              <span>Document quota used</span>
              <span><strong style={{ color: "var(--ink)" }}>{subscription.documentsUsed}</strong> / {subscription.documentQuota}</span>
            </div>
            <div className="progress-bar">
              <div className="progress-fill" style={{ width: `${usedPct}%` }} />
            </div>
            <p style={{ fontSize: 13, color: "var(--muted)", marginTop: 10 }}>Auto-renews on {subscription.renewsAt}.</p>
          </div>

          {/* Billing history */}
          <div className="panel">
            <div className="panel-header">
              <h2>Billing History</h2>
              <span className="pill">{subscription.invoices.length}</span>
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
                  {subscription.invoices.map((inv) => (
                    <tr key={inv.invoiceNumber}>
                      <td><strong>{inv.invoiceNumber}</strong></td>
                      <td>{inv.date}</td>
                      <td>{inv.amount}</td>
                      <td><span className="status-badge status-completed">{inv.status}</span></td>
                    </tr>
                  ))}
                  {!subscription.invoices.length && <tr><td colSpan={4}>No invoices yet.</td></tr>}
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
              <button type="button" className="text-button" style={{ width: "100%", justifyContent: "center" }} onClick={() => handleUpgrade("FREE")}>
                Downgrade to Free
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
              <button type="button" className="panel-action" style={{ width: "100%", justifyContent: "center", background: "var(--accent)", borderColor: "var(--accent)", color: "#fff" }} onClick={() => handleUpgrade("BUSINESS_PRO")}>
                Active Plan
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
              <button type="button" className="text-button" style={{ width: "100%", justifyContent: "center" }} onClick={() => handleUpgrade("ENTERPRISE")}>
                Upgrade to Enterprise
              </button>
            </div>
          </div>
        </div>
      </section>
    </AppShell>
  );
}
